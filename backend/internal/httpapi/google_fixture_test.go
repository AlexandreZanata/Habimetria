package httpapi

import (
	"context"
	"crypto/sha256"
	"encoding/json"
	"net/http/httptest"
	"net/netip"
	"strings"
	"testing"
	"time"

	"vault/internal/googleidentity"
	"vault/internal/httpapi/accountauth"
	"vault/internal/service"
	"vault/internal/service/account"
	"vault/internal/service/panel"
	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"

	"github.com/google/uuid"
)

// fakeGoogle accepts a subject as the token; "down" is Google out of reach.
type fakeGoogle struct{}

func (fakeGoogle) Verify(_ context.Context, idToken, nonce string) (googleidentity.Identity, error) {
	switch {
	case idToken == "down":
		return googleidentity.Identity{}, googleidentity.ErrUnavailable
	case !strings.HasPrefix(idToken, "sub-"):
		return googleidentity.Identity{}, googleidentity.ErrRejected
	}
	return googleidentity.Identity{Subject: idToken, Email: idToken + "@example.test", Name: "Fixture",
		NonceDigest: sha256.Sum256([]byte(nonce)), UsableUntil: time.Now().Add(11 * time.Minute)}, nil
}

// accountSurface is the router of API_SURFACE=account over a real database,
// behind a proxy at 192.0.2.1, which is the peer of every httptest request.
func accountSurface(t *testing.T) accountFixture {
	t.Helper()
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	store := postgres.NewAccountStore(pool)
	p := panel.New(postgres.NewPanelStore(pool))
	google, err := account.NewGoogleEntry(store, fakeGoogle{})
	if err != nil {
		t.Fatal(err)
	}
	h := &AccountHandler{Authentication: account.NewAuthentication(store, p), Credentials: p, Google: google, Deletion: account.NewDeletion(store),
		Sources: accountauth.NewSources([]netip.Prefix{netip.MustParsePrefix("192.0.2.1/32")})}
	return accountFixture{t, ctx, pool, nil, NewAccountRouter(service.NewHealth(pool), h)}
}

func googleBody(token, nonce string) string {
	body, _ := json.Marshal(map[string]any{"id_token": token, "nonce": nonce,
		"device": account.Device{ID: uuid.NewString(), Platform: "android", Label: "Phone"}})
	return string(body)
}

func (f accountFixture) enterWithGoogle(token, nonce string) account.DevicePair {
	f.t.Helper()
	out := f.call("POST", "sessions/google", googleBody(token, nonce), "", 200)
	var pair account.DevicePair
	if err := json.Unmarshal(out.Body.Bytes(), &pair); err != nil || len(pair.Access) != 43 || len(pair.Refresh) != 47 || pair.User == "" {
		f.t.Fatal("not the answer of an entry with a device", err)
	}
	return pair
}

func (f accountFixture) from(source, method, path, body, token string) int {
	r := httptest.NewRequest(method, "http://localhost/api/v1/account"+path, strings.NewReader(body)).WithContext(f.ctx)
	r.Header.Set("Content-Type", "application/json")
	r.Header.Set("X-Real-IP", source)
	if token != "" {
		r.Header.Set("Authorization", "Bearer "+token)
	}
	out := httptest.NewRecorder()
	f.handler.ServeHTTP(out, r)
	if out.Header().Get("Cache-Control") != "no-store" {
		f.t.Fatalf("%s %s may be cached", method, path)
	}
	return out.Code
}
