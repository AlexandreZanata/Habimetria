package account_test

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"testing"
	"time"

	"vault/internal/googleidentity"
	"vault/internal/service/account"
	"vault/internal/testutil"
)

// The reason goes to a log, which must never hold what the error quotes.
func TestFailureReasonNamesTheCauseAndNoPersonIntegration(t *testing.T) {
	f := setup(t)
	f.exec(t, `INSERT INTO users(email) VALUES('one@example.test')`)
	_, taken := f.pool.Exec(f.ctx, `INSERT INTO users(email) VALUES('one@example.test')`)
	late, cancel := context.WithTimeout(f.ctx, 20*time.Millisecond)
	defer cancel()
	_, slow := f.pool.Exec(late, `SELECT pg_sleep(5)`)
	entry := f.google(t, googleAccounts{"sub-1": person("two@example.test", "Two")})
	_, refused := entry.Enter(f.ctx, "unknown", "n1", device(), address)
	_, unreachable := entry.Enter(f.ctx, "unavailable", "n1", device(), address)
	noSource := f.deletion().ByHolder(f.ctx, holder(enter(t, f, entry, "sub-1", "n1", device())), "")
	for want, err := range map[string]error{
		"SQLSTATE 23505":         fmt.Errorf("one@example.test: %w", taken),
		"no answer in time":      slow,
		"identity rejected":      refused,
		"identity unavailable":   unreachable,
		"without a source":       noSource,
		"failure of type *error": errors.New("one@example.test"),
	} {
		kind, detail := account.FailureReason(err)
		if !strings.Contains(kind, want) || strings.Contains(kind+detail, "@") {
			t.Errorf("%s: %q, %q", want, kind, detail)
		}
	}
	if !errors.Is(refused, googleidentity.ErrRejected) || strings.Contains(refused.Error(), "google") {
		t.Error("the refusal lost its cause or tells it to who asked:", refused)
	}
}

func TestOneAccountForTheOperatorIntegration(t *testing.T) {
	f := setup(t)
	pair := enter(t, f, f.google(t, googleAccounts{"sub-1": person("one@example.test", "One")}), "sub-1", "n1", device())
	d := f.deletion()
	if data, err := d.Export(f.ctx, pair.User); err != nil || !strings.Contains(data, "one@example.test") || strings.Contains(data, pair.Refresh) {
		t.Error("wrong export", err)
	}
	if err := d.ByOperator(f.ctx, pair.User); err != nil {
		t.Fatal(err)
	}
	list, err := d.Deleted(f.ctx)
	if err != nil || len(list) != 1 || list[0].ID != pair.User {
		t.Fatal("the deletion is not listed", list, err)
	}
	// The same list over a database that already knows it changes nothing.
	list = append(list, list[0])
	list[1].ID = testutil.ID(1)
	if result, err := d.Replay(f.ctx, list); err != nil || result.Erased != 0 || result.Already != 1 || result.Absent != 1 {
		t.Error("wrong replay", result, err)
	}
}
