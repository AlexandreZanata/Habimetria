package googleidentity

import (
	"crypto/x509"
	"encoding/pem"
	"errors"
	"strings"
	"testing"

	"github.com/golang-jwt/jwt/v5"
)

// The claims are always good; only the proof of who signed them changes.
func TestVerifySignatureRules(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey()), published("two", secondKey())))
	v, clock := testVerifier(t, server.URL)
	claims := goodClaims(clock.now(), nil)
	accepted := good(t, "one", firstKey(), clock.now())
	if _, err := v.Verify(t.Context(), accepted, vectorNonce); err != nil {
		t.Fatal(err)
	}
	der, err := x509.MarshalPKIXPublicKey(&firstKey().PublicKey)
	if err != nil {
		t.Fatal(err)
	}
	public := pem.EncodeToMemory(&pem.Block{Type: "PUBLIC KEY", Bytes: der})
	parts := strings.Split(accepted, ".")
	other := strings.Split(signed(t, jwt.SigningMethodRS256, "one", firstKey(), goodClaims(clock.now(), jwt.MapClaims{"sub": "1"})), ".")
	for name, token := range map[string]string{
		"key of another":           signed(t, jwt.SigningMethodRS256, "one", secondKey(), claims),
		"key under another id":     signed(t, jwt.SigningMethodRS256, "two", firstKey(), claims),
		"unknown key id":           signed(t, jwt.SigningMethodRS256, "three", firstKey(), claims),
		"no key id":                signed(t, jwt.SigningMethodRS256, nil, firstKey(), claims),
		"key id as a number":       signed(t, jwt.SigningMethodRS256, 1, firstKey(), claims),
		"alg none":                 signed(t, jwt.SigningMethodNone, "one", jwt.UnsafeAllowNoneSignatureType, claims),
		"HS256 by the PEM key":     signed(t, jwt.SigningMethodHS256, "one", public, claims),
		"HS256 by the DER key":     signed(t, jwt.SigningMethodHS256, "one", der, claims),
		"RS512":                    signed(t, jwt.SigningMethodRS512, "one", firstKey(), claims),
		"PS256":                    signed(t, jwt.SigningMethodPS256, "one", firstKey(), claims),
		"claims changed":           parts[0] + "." + other[1] + "." + parts[2],
		"no signature":             parts[0] + "." + parts[1] + ".",
		"two parts":                parts[0] + "." + parts[1],
		"four parts":               accepted + ".",
		"empty":                    "",
		"text that is not a token": "a.b.c",
	} {
		if got, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, ErrRejected) || got != (Identity{}) {
			t.Errorf("%s: error %v", name, err)
		}
	}
}

func TestTokenWithoutKeyIDDoesNotReachGoogle(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	token := signed(t, jwt.SigningMethodRS256, nil, firstKey(), goodClaims(clock.now(), nil))
	if _, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, ErrRejected) || server.fetches.Load() != 0 {
		t.Errorf("error %v, %d fetches", err, server.fetches.Load())
	}
}
