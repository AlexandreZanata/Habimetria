package account_test

import (
	"errors"
	"fmt"
	"sync"
	"testing"
	"time"

	"vault/internal/service/account"
	"vault/internal/store/postgres"
)

// together starts every step at once and returns their results in order.
func together(steps ...func() error) []error {
	results := make([]error, len(steps))
	start := make(chan struct{})
	var wg sync.WaitGroup
	for i, step := range steps {
		wg.Go(func() {
			<-start
			results[i] = step()
		})
	}
	close(start)
	wg.Wait()
	return results
}

// waiting returns when this many statements wait for a lock of another
// transaction, so a race happens in the order the test chose.
func (f fixture) waiting(t *testing.T, blocked int) {
	t.Helper()
	for range 500 {
		if f.count(t, `SELECT count(*) FROM pg_stat_activity WHERE datname=current_database() AND wait_event_type='Lock'`) >= blocked {
			return
		}
		time.Sleep(10 * time.Millisecond)
	}
	t.Fatal("nothing waited for the lock")
}

func TestTwoFirstEntriesCreateOneUserIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	var steps []func() error
	pairs := make([]account.DevicePair, 6)
	for i := range pairs {
		steps = append(steps, func() (err error) {
			pairs[i], err = entry.Enter(f.ctx, "sub-1", fmt.Sprint("n", i), device(), address)
			return err
		})
	}
	for _, err := range together(steps...) {
		if err != nil {
			t.Fatal("a concurrent first entry failed", err)
		}
	}
	auth, _ := f.authentication()
	for _, pair := range pairs {
		if _, err := auth.Session(f.ctx, pair.Access); err != nil || pair.User != pairs[0].User {
			t.Fatal("a concurrent first entry got another User or no session", err)
		}
	}
	if f.count(t, `SELECT count(*) FROM users`) != 1 {
		t.Fatal("more than one User for one Google Account")
	}
}

func TestOneTokenEntersOnceIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	step := func() error {
		_, err := entry.Enter(f.ctx, "sub-1", "same", device(), address)
		return err
	}
	accepted := 0
	for _, err := range together(step, step, step, step) {
		if err == nil {
			accepted++
		} else if !errors.Is(err, postgres.ErrNotFound) {
			t.Fatal(err)
		}
	}
	if accepted != 1 || f.count(t, `SELECT count(*) FROM account_device_sessions`) != 1 {
		t.Fatalf("one token entered %d times", accepted)
	}
}

// Each pair below runs in both orders: the first step holds the User until the
// second one waits for it.
func TestEntryAgainstDeletionIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	first := enter(t, f, entry, "sub-1", "n1", device())

	// The deletion wins: the entry that waited makes a new User.
	hold, err := f.pool.Begin(f.ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = hold.Rollback(f.ctx) }()
	if _, err := hold.Exec(f.ctx, `SELECT 1 FROM users WHERE id=$1 FOR UPDATE`, first.User); err != nil {
		t.Fatal(err)
	}
	deleted := make(chan error, 1)
	go func() { deleted <- f.deletion().ByHolder(f.ctx, holder(first), address) }()
	f.waiting(t, 1)
	var second account.DevicePair
	entered := make(chan error, 1)
	go func() {
		var err error
		second, err = entry.Enter(f.ctx, "sub-1", "n2", device(), address)
		entered <- err
	}()
	f.waiting(t, 2)
	if err := hold.Rollback(f.ctx); err != nil {
		t.Fatal(err)
	}
	if err := errors.Join(<-deleted, <-entered); err != nil {
		t.Fatal(err)
	}
	if second.User == first.User {
		t.Fatal("a deleted User entered again")
	}
	if f.count(t, `SELECT count(*) FROM account_device_sessions WHERE user_id=$1`, first.User) != 0 {
		t.Fatal("a session stayed with the deleted User")
	}

	// The entry wins, or loses, at random: a session never survives its account.
	for i := range 8 {
		var pair account.DevicePair
		current := f.session(t, f.text(t, `SELECT user_id::text FROM account_google_identities`))
		results := together(
			func() (err error) {
				pair, err = entry.Enter(f.ctx, "sub-1", fmt.Sprint("race", i), device(), address)
				return err
			},
			func() error { return f.deletion().ByHolder(f.ctx, current, address) })
		if results[0] != nil || results[1] != nil {
			t.Fatal(results)
		}
		if n := f.count(t, `SELECT count(*) FROM account_device_sessions s JOIN users u ON u.id=s.user_id WHERE u.deleted_at IS NOT NULL`); n != 0 {
			t.Fatal("a session of a deleted User survived")
		}
		if f.count(t, `SELECT count(*) FROM account_google_identities`) == 0 {
			pair = enter(t, f, entry, "sub-1", fmt.Sprint("again", i), device())
		}
		if pair.User == "" {
			t.Fatal("no User after the race")
		}
	}
}
