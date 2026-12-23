package googleidentity

import (
	"crypto/rand"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"maps"
	"math/big"
	"net/http"
	"net/http/httptest"
	"sync"
	"sync/atomic"
	"testing"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

const (
	testClient = "habimetria-test.apps.googleusercontent.com"
	// The vector of the contract: bytes 00 to 1f.
	vectorNonce = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8"
	vectorClaim = "Yw3NKWbEM2aRElRIu7JbT_QSpJxzLbLIq8G4WBvXEN0"
)

var testStart = time.Date(2026, 12, 23, 12, 0, 0, 0, time.UTC)

func newRSA(bits int) func() *rsa.PrivateKey {
	return sync.OnceValue(func() *rsa.PrivateKey {
		key, err := rsa.GenerateKey(rand.Reader, bits)
		if err != nil {
			panic(err)
		}
		return key
	})
}

// Generated once: making RSA keys is the slow part of these tests.
var firstKey, secondKey, weakKey = newRSA(2048), newRSA(2048), newRSA(1024)

type testClock struct{ offset atomic.Int64 }

func (c *testClock) now() time.Time { return testStart.Add(time.Duration(c.offset.Load())) }

func (c *testClock) advance(d time.Duration) { c.offset.Add(int64(d)) }

// keyServer stands for Google's key endpoint.
type keyServer struct {
	*httptest.Server
	fetches atomic.Int32
	mu      sync.Mutex
	answer  http.HandlerFunc
}

func (s *keyServer) set(answer http.HandlerFunc) {
	s.mu.Lock()
	defer s.mu.Unlock()
	s.answer = answer
}

func newKeyServer(t *testing.T, answer http.HandlerFunc) *keyServer {
	s := &keyServer{answer: answer}
	s.Server = httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		s.fetches.Add(1)
		s.mu.Lock()
		answer := s.answer
		s.mu.Unlock()
		answer(w, r)
	}))
	t.Cleanup(s.Close)
	return s
}

func published(kid string, key *rsa.PrivateKey) map[string]any {
	encode := base64.RawURLEncoding.EncodeToString
	return map[string]any{
		"kty": "RSA", "use": "sig", "alg": "RS256", "kid": kid,
		"n": encode(key.N.Bytes()), "e": encode(big.NewInt(int64(key.E)).Bytes()),
	}
}

func publish(cacheControl string, keys ...map[string]any) http.HandlerFunc {
	return func(w http.ResponseWriter, _ *http.Request) {
		if cacheControl != "" {
			w.Header().Set("Cache-Control", cacheControl)
		}
		_ = json.NewEncoder(w).Encode(map[string]any{"keys": keys})
	}
}

func down(w http.ResponseWriter, _ *http.Request) { w.WriteHeader(http.StatusBadGateway) }

func testVerifier(t *testing.T, address string) (*Verifier, *testClock) {
	t.Helper()
	clock := &testClock{}
	v, err := newVerifier(testClient, http.DefaultClient, clock.now, address)
	if err != nil {
		t.Fatal(err)
	}
	return v, clock
}

// goodClaims are accepted at now; a nil value in changes removes the claim.
func goodClaims(now time.Time, changes jwt.MapClaims) jwt.MapClaims {
	claims := jwt.MapClaims{
		"iss": "https://accounts.google.com", "aud": testClient, "azp": "android-client",
		"sub": "110169484474386276334", "email": "ana@example.com", "email_verified": true,
		"name": "Ana Lima", "nonce": vectorClaim,
		"iat": now.Unix(), "exp": now.Add(time.Hour).Unix(),
	}
	maps.Copy(claims, changes)
	maps.DeleteFunc(claims, func(_ string, value any) bool { return value == nil })
	return claims
}

func signed(t *testing.T, method jwt.SigningMethod, kid any, key any, claims jwt.MapClaims) string {
	t.Helper()
	token := jwt.NewWithClaims(method, claims)
	if kid != nil {
		token.Header["kid"] = kid
	}
	text, err := token.SignedString(key)
	if err != nil {
		t.Fatal(err)
	}
	return text
}

func good(t *testing.T, kid string, key *rsa.PrivateKey, now time.Time) string {
	t.Helper()
	return signed(t, jwt.SigningMethodRS256, kid, key, goodClaims(now, nil))
}
