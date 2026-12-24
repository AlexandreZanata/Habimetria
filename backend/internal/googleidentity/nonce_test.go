package googleidentity

import (
	"errors"
	"strings"
	"testing"
)

func TestNonceVectorOfTheContract(t *testing.T) {
	if got, ok := nonceClaim(vectorNonce); !ok || got != vectorClaim {
		t.Fatalf("nonce claim %q, %v", got, ok)
	}
}

func TestNonceHasOneText(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	token := good(t, "one", firstKey(), clock.now())
	for name, nonce := range map[string]string{
		"padded":              vectorNonce + "=",
		"loose trailing bits": strings.TrimSuffix(vectorNonce, "8") + "9",
		"line break inside":   vectorNonce[:20] + "\n" + vectorNonce[20:],
		"line break after":    vectorNonce + "\r\n",
		"31 bytes":            vectorNonce[:41] + "g",
		"33 bytes":            vectorNonce + "A",
		"standard alphabet":   strings.Repeat("+", 42) + "8",
		"empty":               "",
	} {
		if _, ok := nonceClaim(nonce); ok {
			t.Errorf("%s: taken as 32 bytes", name)
		}
		if _, err := v.Verify(t.Context(), token, nonce); !errors.Is(err, ErrRejected) {
			t.Errorf("%s: error %v", name, err)
		}
	}
	if server.fetches.Load() != 0 {
		t.Error("a malformed nonce reached Google")
	}
	if _, err := v.Verify(t.Context(), token, vectorNonce); err != nil {
		t.Errorf("the exact text was refused: %v", err)
	}
}
