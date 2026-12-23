package account_test

import (
	"errors"
	"testing"
	"time"

	"vault/internal/store/postgres"

	"github.com/google/uuid"
)

func TestGoogleTokenUsesExpireIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", ""),
		"old": {Email: "old@example.test", UsableUntil: time.Now().Add(-time.Hour)},
		"new": {Email: "new@example.test", UsableUntil: time.Now().Add(-time.Minute)}})
	enter(t, f, entry, "old", "n1", device())
	enter(t, f, entry, "new", "n2", device())
	enter(t, f, entry, "sub-1", "n3", device())
	// "new" may still be accepted by a clock a little behind this one.
	if n := f.count(t, `SELECT count(*) FROM account_google_uses`); n != 2 {
		t.Fatalf("%d token uses kept", n)
	}
}

func TestGoogleOverTheLimitEndsTheOldestIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "")})
	auth, _ := f.authentication()
	first := enter(t, f, entry, "sub-1", "n0", device())
	f.exec(t, `UPDATE account_device_sessions SET created_at=created_at-interval '5 days',expires_at=expires_at-interval '5 days'`)
	if _, err := f.pool.Exec(f.ctx, `INSERT INTO account_device_sessions(id,user_id,device_id,platform,label,created_at,expires_at)
		SELECT gen_random_uuid(),$1,gen_random_uuid(),'android','n'||n,now()-n*interval '1 hour',now()-n*interval '1 hour'+interval '30 days' FROM generate_series(1,19) n`, first.User); err != nil {
		t.Fatal(err)
	}
	twentieth := enter(t, f, entry, "sub-1", "n1", device())
	if _, err := auth.Session(f.ctx, first.Access); !errors.Is(err, postgres.ErrNotFound) {
		t.Fatal("the oldest session went on")
	}
	enter(t, f, entry, "sub-1", "n2", device())
	live := f.text(t, `SELECT count(*)||' '||bool_or(label='n19')||' '||bool_or(label='n18') FROM account_device_sessions WHERE revoked_at IS NULL`)
	if live != "20 false true" {
		t.Fatalf("live sessions: %s", live)
	}
	if _, err := auth.Session(f.ctx, twentieth.Access); err != nil {
		t.Fatal("a newer session ended", err)
	}
}

func TestPasswordEntryNeverMatchesAnAbsentPasswordIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "")})
	user := enter(t, f, entry, "sub-1", "n1", device()).User
	store := postgres.NewAccountStore(f.pool)
	for _, absent := range [][]byte{nil, {}} {
		if _, err := store.StartDevice(f.ctx, user, uuid.NewString(), absent, make([]byte, 32), make([]byte, 32), postgres.Device(device()), address); !errors.Is(err, postgres.ErrNotFound) {
			t.Fatal("an absent password opened a device session", err)
		}
		if err := store.StartAccess(f.ctx, user, absent, make([]byte, 32), address); !errors.Is(err, postgres.ErrNotFound) {
			t.Fatal("an absent password opened a session", err)
		}
	}
	auth, _ := f.authentication()
	if _, err := auth.Login(f.ctx, "one@example.test", "", address); err == nil {
		t.Fatal("an empty password entered")
	}
}
