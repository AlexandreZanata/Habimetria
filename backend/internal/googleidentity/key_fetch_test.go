package googleidentity

import (
	"errors"
	"maps"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

func TestKeysLastAsCacheControlSays(t *testing.T) {
	for header, want := range map[string]time.Duration{
		"public, max-age=19800, must-revalidate, no-transform": 19800 * time.Second,
		"Max-Age=600":                   10 * time.Minute,
		`max-age="600"`:                 10 * time.Minute,
		"max-age=1":                     5 * time.Minute,
		"max-age=-600":                  5 * time.Minute,
		"max-age=soon":                  5 * time.Minute,
		"no-store":                      5 * time.Minute,
		"s-maxage=600":                  5 * time.Minute,
		"":                              5 * time.Minute,
		"max-age=86401":                 24 * time.Hour,
		"max-age=99999999999":           24 * time.Hour,
		"max-age=999999999999999999999": 24 * time.Hour,
	} {
		server := newKeyServer(t, publish(header, published("one", firstKey())))
		v, clock := testVerifier(t, server.URL)
		for _, step := range []struct {
			wait    time.Duration
			fetches int32
		}{{0, 1}, {want - time.Second, 1}, {time.Second, 2}} {
			clock.advance(step.wait)
			_, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce)
			if err != nil || server.fetches.Load() != step.fetches {
				t.Errorf("%q: error %v, %d fetches, want %d", header, err, server.fetches.Load(), step.fetches)
			}
		}
	}
}

func TestOnlyStrongSigningKeysCount(t *testing.T) {
	change := func(name string, value any) map[string]any {
		key := published("one", firstKey())
		maps.Copy(key, map[string]any{name: value})
		return key
	}
	padded := published("one", firstKey())["n"].(string) + "="
	for name, test := range map[string]struct {
		key  map[string]any
		want error
	}{
		"usable":            {published("one", firstKey()), nil},
		"no algorithm":      {change("alg", ""), nil},
		"other algorithm":   {change("alg", "RS512"), ErrRejected},
		"encryption key":    {change("use", "enc"), ErrRejected},
		"no use":            {change("use", ""), ErrRejected},
		"other kind":        {change("kty", "EC"), ErrRejected},
		"padded modulus":    {change("n", padded), ErrRejected},
		"no exponent":       {change("e", ""), ErrRejected},
		"exponent 1":        {change("e", "AQ"), ErrRejected},
		"exponent too long": {change("e", "AQAAAAAAAQAB"), ErrRejected},
	} {
		server := newKeyServer(t, publish("max-age=3600", test.key, published("two", secondKey())))
		v, clock := testVerifier(t, server.URL)
		if _, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce); !errors.Is(err, test.want) {
			t.Errorf("%s: error %v", name, err)
		}
		if _, err := v.Verify(t.Context(), good(t, "two", secondKey(), clock.now()), vectorNonce); err != nil {
			t.Errorf("%s: spoiled the other key: %v", name, err)
		}
	}
	server := newKeyServer(t, publish("max-age=3600", published("weak", weakKey()), published("two", secondKey())))
	v, clock := testVerifier(t, server.URL)
	if _, err := v.Verify(t.Context(), good(t, "weak", weakKey(), clock.now()), vectorNonce); !errors.Is(err, ErrRejected) {
		t.Errorf("key of 1024 bits: %v", err)
	}
}

func TestBadKeyAnswersDecideNothing(t *testing.T) {
	elsewhere := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	huge := published("one", firstKey())
	huge["x5c"] = strings.Repeat("a", maxKeyBody)
	for name, answer := range map[string]http.HandlerFunc{
		"huge":          publish("max-age=3600", huge),
		"empty set":     publish("max-age=3600"),
		"no usable key": publish("max-age=3600", published("one", weakKey())),
		"not JSON":      func(w http.ResponseWriter, _ *http.Request) { _, _ = w.Write([]byte("<html>")) },
		"error with keys": func(w http.ResponseWriter, r *http.Request) {
			w.WriteHeader(http.StatusInternalServerError)
			publish("", published("one", firstKey()))(w, r)
		},
		"another address": func(w http.ResponseWriter, r *http.Request) {
			http.Redirect(w, r, elsewhere.URL, http.StatusFound)
		},
		"cut short": func(w http.ResponseWriter, _ *http.Request) {
			w.Header().Set("Content-Length", "100")
			_, _ = w.Write([]byte("{"))
		},
	} {
		v, clock := testVerifier(t, newKeyServer(t, answer).URL)
		token := good(t, "one", firstKey(), clock.now())
		if _, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, ErrUnavailable) {
			t.Errorf("%s: error %v", name, err)
		}
	}
}

type recorded struct{ address string }

func (r *recorded) RoundTrip(request *http.Request) (*http.Response, error) {
	r.address = request.Method + " " + request.URL.String()
	answer := httptest.NewRecorder()
	publish("max-age=3600", published("one", firstKey()))(answer, request)
	return answer.Result(), nil
}

func TestNewReadsTheKeysOfGoogle(t *testing.T) {
	google := &recorded{}
	v, err := New(testClient, &http.Client{Transport: google}, (&testClock{}).now)
	if err != nil {
		t.Fatal(err)
	}
	if _, err := v.Verify(t.Context(), good(t, "one", firstKey(), testStart), vectorNonce); err != nil {
		t.Fatal(err)
	}
	if google.address != "GET https://www.googleapis.com/oauth2/v3/certs" {
		t.Errorf("keys read from %q", google.address)
	}
}
