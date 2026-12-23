package account_test

import (
	"errors"
	"testing"

	"vault/internal/store/postgres"
)

// ordered runs two steps on one User: the first one gets to it first, and the
// second one waits for it.
func (f fixture) ordered(t *testing.T, user string, first, second func() error) (error, error) {
	t.Helper()
	hold, err := f.pool.Begin(f.ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = hold.Rollback(f.ctx) }()
	if _, err := hold.Exec(f.ctx, `SELECT 1 FROM users WHERE id=$1 FOR UPDATE`, user); err != nil {
		t.Fatal(err)
	}
	one, two := make(chan error, 1), make(chan error, 1)
	go func() { one <- first() }()
	f.waiting(t, 1)
	go func() { two <- second() }()
	f.waiting(t, 2)
	if err := hold.Rollback(f.ctx); err != nil {
		t.Fatal(err)
	}
	return <-one, <-two
}

func TestRenewalAgainstDeletionIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	auth, _ := f.authentication()
	for _, deletionFirst := range []bool{true, false} {
		d := device()
		pair := enter(t, f, entry, "sub-1", d.ID, d)
		var renewed string
		renew := func() error {
			next, err := auth.Refresh(f.ctx, pair.Refresh, d.ID, address)
			renewed = next.Access
			return err
		}
		remove := func() error { return f.deletion().ByHolder(f.ctx, pair.User, address) }
		var renewal, deletion error
		if deletionFirst {
			deletion, renewal = f.ordered(t, pair.User, remove, renew)
			if !errors.Is(renewal, postgres.ErrNotFound) {
				t.Fatal("a deleted User renewed", renewal)
			}
		} else {
			renewal, deletion = f.ordered(t, pair.User, renew, remove)
			if renewal != nil {
				t.Fatal(renewal)
			}
			if _, err := auth.Session(f.ctx, renewed); !errors.Is(err, postgres.ErrNotFound) {
				t.Fatal("the renewed session survived the deletion")
			}
		}
		if deletion != nil {
			t.Fatal(deletion)
		}
		if f.count(t, `SELECT count(*) FROM account_device_sessions`) != 0 || f.count(t, `SELECT count(*) FROM account_access_sessions`) != 0 {
			t.Fatal("authority left after the deletion")
		}
	}
}

func TestNewPropertyAgainstDeletionIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	panel := postgres.NewPanelStore(f.pool)
	for _, deletionFirst := range []bool{true, false} {
		user := enter(t, f, entry, "sub-1", device().ID, device()).User
		create := func() error { return panel.CreateOwnedProperty(f.ctx, user, "Fixture address") }
		remove := func() error { return f.deletion().ByHolder(f.ctx, user, address) }
		if deletionFirst {
			deletion, creation := f.ordered(t, user, remove, create)
			if deletion != nil || !errors.Is(creation, postgres.ErrPanelDenied) {
				t.Fatal(deletion, creation)
			}
		} else {
			creation, deletion := f.ordered(t, user, create, remove)
			if creation != nil || !errors.Is(deletion, postgres.ErrHostedData) {
				t.Fatal(creation, deletion)
			}
		}
		if f.count(t, `SELECT count(*) FROM properties p JOIN users u ON u.id=p.owner_user_id WHERE u.deleted_at IS NOT NULL`) != 0 {
			t.Fatal("a deleted User owns a Property")
		}
	}
}

func TestReturnAgainstInactiveDeletionIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")})
	d := device()
	pair := enter(t, f, entry, "sub-1", "n1", d)
	f.exec(t, `UPDATE account_google_identities SET last_seen_at=now()-interval '25 months'`)
	auth, _ := f.authentication()
	erased := -1
	renewal, deletion := f.ordered(t, pair.User,
		func() error { _, err := auth.Refresh(f.ctx, pair.Refresh, d.ID, address); return err },
		func() error {
			result, err := f.deletion().Unused(f.ctx, 24)
			erased = result.Erased
			return err
		})
	if renewal != nil || deletion != nil || erased != 0 {
		t.Fatal("an account that came back was erased as unused", renewal, deletion, erased)
	}
}
