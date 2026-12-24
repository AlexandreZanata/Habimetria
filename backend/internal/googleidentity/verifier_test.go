package googleidentity

import (
	"crypto/sha256"
	"errors"
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

func TestVerifyReturnsTheIdentity(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	got, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce)
	want := Identity{
		Subject: "110169484474386276334", Email: "ana@example.com", Name: "Ana Lima",
		NonceDigest: sha256.Sum256([]byte(vectorClaim)), UsableUntil: testStart.Add(11 * time.Minute),
	}
	if err != nil || got.Subject != want.Subject || got.Email != want.Email || got.Name != want.Name ||
		got.NonceDigest != want.NonceDigest || !got.UsableUntil.Equal(want.UsableUntil) {
		t.Fatalf("identity differs, error %v", err)
	}
}

// Every token differs from an accepted one only in the claims named here.
func TestVerifyClaimRules(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	at := func(d time.Duration) int64 { return testStart.Add(d).Unix() }
	long := strings.Repeat("a", 64) + "@" + strings.Repeat("b.", 100)
	for name, test := range map[string]struct {
		changes  jwt.MapClaims
		accepted bool
	}{
		"unchanged":               {nil, true},
		"issuer without scheme":   {jwt.MapClaims{"iss": "accounts.google.com"}, true},
		"other issuer":            {jwt.MapClaims{"iss": "https://accounts.google.com.example.com"}, false},
		"issuer with http":        {jwt.MapClaims{"iss": "http://accounts.google.com"}, false},
		"no issuer":               {jwt.MapClaims{"iss": nil}, false},
		"one audience in a list":  {jwt.MapClaims{"aud": []string{testClient}}, true},
		"two audiences":           {jwt.MapClaims{"aud": []string{testClient, "other"}}, false},
		"other audience":          {jwt.MapClaims{"aud": "other"}, false},
		"no audience":             {jwt.MapClaims{"aud": nil}, false},
		"expired in tolerance":    {jwt.MapClaims{"exp": at(-59 * time.Second)}, true},
		"expired":                 {jwt.MapClaims{"exp": at(-time.Minute)}, false},
		"no expiry":               {jwt.MapClaims{"exp": nil}, false},
		"almost too old":          {jwt.MapClaims{"iat": at(-11*time.Minute + time.Second)}, true},
		"too old":                 {jwt.MapClaims{"iat": at(-11 * time.Minute)}, false},
		"future in tolerance":     {jwt.MapClaims{"iat": at(time.Minute)}, true},
		"future":                  {jwt.MapClaims{"iat": at(time.Minute + time.Second)}, false},
		"no issue time":           {jwt.MapClaims{"iat": nil}, false},
		"other nonce":             {jwt.MapClaims{"nonce": "Zw3NKWbEM2aRElRIu7JbT_QSpJxzLbLIq8G4WBvXEN0"}, false},
		"padded nonce":            {jwt.MapClaims{"nonce": vectorClaim + "="}, false},
		"nonce without digest":    {jwt.MapClaims{"nonce": vectorNonce}, false},
		"no nonce":                {jwt.MapClaims{"nonce": nil}, false},
		"longest subject":         {jwt.MapClaims{"sub": strings.Repeat("9", 255)}, true},
		"subject too long":        {jwt.MapClaims{"sub": strings.Repeat("9", 256)}, false},
		"empty subject":           {jwt.MapClaims{"sub": ""}, false},
		"no subject":              {jwt.MapClaims{"sub": nil}, false},
		"subject not ASCII":       {jwt.MapClaims{"sub": "11016948447438627633４"}, false},
		"subject with a control":  {jwt.MapClaims{"sub": "110169\x00"}, false},
		"subject as a number":     {jwt.MapClaims{"sub": 110169}, false},
		"e-mail not verified":     {jwt.MapClaims{"email_verified": false}, false},
		"e-mail verified as text": {jwt.MapClaims{"email_verified": "true"}, false},
		"no e-mail verification":  {jwt.MapClaims{"email_verified": nil}, false},
		"longest e-mail":          {jwt.MapClaims{"email": long[:251] + "com"}, true},
		"e-mail too long":         {jwt.MapClaims{"email": long[:251] + "comm"}, false},
		"e-mail not ASCII":        {jwt.MapClaims{"email": "anã@example.com"}, false},
		"e-mail with a name":      {jwt.MapClaims{"email": "Ana <ana@example.com>"}, false},
		"not an e-mail":           {jwt.MapClaims{"email": "ana"}, false},
		"no e-mail":               {jwt.MapClaims{"email": nil}, false},
		"no name":                 {jwt.MapClaims{"name": nil}, true},
	} {
		token := signed(t, jwt.SigningMethodRS256, "one", firstKey(), goodClaims(clock.now(), test.changes))
		got, err := v.Verify(t.Context(), token, vectorNonce)
		if test.accepted && err != nil {
			t.Errorf("%s: refused: %v", name, err)
		}
		// The rule goes to the log, so it must quote nothing of the token.
		if err != nil {
			for _, claim := range goodClaims(clock.now(), test.changes) {
				if text, ok := claim.(string); ok && text != "" && strings.Contains(err.Error(), text) {
					t.Errorf("%s: the reason quotes %q", name, text)
				}
			}
		}
		if !test.accepted && (!errors.Is(err, ErrRejected) || got != (Identity{})) {
			t.Errorf("%s: error %v", name, err)
		}
	}
	if server.fetches.Load() != 1 {
		t.Errorf("%d fetches for one known key", server.fetches.Load())
	}
}

func TestVerifyCleansNameAndEmail(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	for _, test := range []struct{ name, want string }{
		{" \tAna Lima\n ", "Ana Lima"}, {"Ana\x00 \x1b[31mLima\u0085", "Ana [31mLima"}, {"\n \t", ""},
		{strings.Repeat("é", 101), strings.Repeat("é", 100)}, {strings.Repeat("a", 99) + " b", strings.Repeat("a", 99)},
	} {
		changes := jwt.MapClaims{"name": test.name, "email": " Ana@Example.COM "}
		token := signed(t, jwt.SigningMethodRS256, "one", firstKey(), goodClaims(clock.now(), changes))
		got, err := v.Verify(t.Context(), token, vectorNonce)
		if err != nil || got.Name != test.want || got.Email != "ana@example.com" {
			t.Errorf("name %q became %q, error %v", test.name, got.Name, err)
		}
	}
}

func TestNewNeedsAClientID(t *testing.T) {
	for _, id := range []string{"", " ", testClient + "\n"} {
		if v, err := New(id, http.DefaultClient, time.Now); err == nil || v != nil {
			t.Errorf("client id %q accepted", id)
		}
	}
	if _, err := New(testClient, nil, nil); err != nil {
		t.Errorf("defaults refused: %v", err)
	}
}

func TestReasonNamesTheRule(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	expect := func(want, token string) {
		t.Helper()
		_, err := v.Verify(t.Context(), token, vectorNonce)
		if kind, detail := Reason(err); !strings.Contains(kind+": "+detail, want) {
			t.Errorf("%s: %q, %q", want, kind, detail)
		}
	}
	for want, claims := range map[string]jwt.MapClaims{
		"audience": {"aud": "other"}, "expired": {"exp": testStart.Add(-time.Hour).Unix()},
		"issuer": {"iss": "other"}, "too old": {"iat": testStart.Add(-time.Hour).Unix()}, "e-mail": {"email_verified": false},
	} {
		expect(want, signed(t, jwt.SigningMethodRS256, "one", firstKey(), goodClaims(clock.now(), claims)))
	}
	expect("signature", good(t, "one", secondKey(), clock.now()))
	expect("unknown key", good(t, "two", secondKey(), clock.now()))
	server.Close()
	clock.advance(2 * time.Hour)
	expect("unavailable: fetch keys", good(t, "one", firstKey(), clock.now()))
}
