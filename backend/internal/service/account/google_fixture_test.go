package account_test

import (
	"context"
	"crypto/sha256"
	"testing"
	"time"

	"vault/internal/googleidentity"
	"vault/internal/service/account"
	"vault/internal/store/postgres"
)

const address = "192.0.2.1"

// googleAccounts stands in for Google: the ID token is the subject, and each
// nonce makes another token. The real check has its own tests.
type googleAccounts map[string]googleidentity.Identity

func (g googleAccounts) Verify(_ context.Context, idToken, nonce string) (googleidentity.Identity, error) {
	identity, ok := g[idToken]
	if idToken == "unavailable" {
		return identity, googleidentity.ErrUnavailable
	}
	if !ok {
		return identity, googleidentity.ErrRejected
	}
	identity.Subject, identity.NonceDigest = idToken, sha256.Sum256([]byte(nonce))
	if identity.UsableUntil.IsZero() {
		identity.UsableUntil = time.Now().Add(11 * time.Minute)
	}
	return identity, nil
}

func person(email, name string) googleidentity.Identity {
	return googleidentity.Identity{Email: email, Name: name}
}

func (f fixture) google(t *testing.T, accounts googleAccounts) *account.GoogleEntry {
	t.Helper()
	entry, err := account.NewGoogleEntry(postgres.NewAccountStore(f.pool), accounts)
	if err != nil {
		t.Fatal(err)
	}
	return entry
}

func (f fixture) deletion() *account.Deletion {
	return account.NewDeletion(postgres.NewAccountStore(f.pool))
}

func enter(t *testing.T, f fixture, entry *account.GoogleEntry, sub, nonce string, d account.Device) account.DevicePair {
	t.Helper()
	pair, err := entry.Enter(f.ctx, sub, nonce, d, address)
	if err != nil {
		t.Fatal(err)
	}
	return pair
}

// holder is who Session recognizes for this pair of tokens.
func holder(pair account.DevicePair) postgres.Authority {
	by := postgres.Authority{Family: pair.ID}
	by.ID = pair.User
	return by
}

// session opens one more session for a User, without an entry.
func (f fixture) session(t *testing.T, user string) postgres.Authority {
	t.Helper()
	pair := account.DevicePair{User: user}
	pair.ID = f.text(t, `INSERT INTO account_device_sessions(id,user_id,device_id,platform,label)
		VALUES(gen_random_uuid(),$1,gen_random_uuid(),'android','fixture') RETURNING id::text`, user)
	return holder(pair)
}

func (f fixture) count(t *testing.T, query string, args ...any) int {
	t.Helper()
	var n int
	if err := f.pool.QueryRow(f.ctx, query, args...).Scan(&n); err != nil {
		t.Fatal(err)
	}
	return n
}

func (f fixture) text(t *testing.T, query string, args ...any) string {
	t.Helper()
	var s string
	if err := f.pool.QueryRow(f.ctx, query, args...).Scan(&s); err != nil {
		t.Fatal(err)
	}
	return s
}
