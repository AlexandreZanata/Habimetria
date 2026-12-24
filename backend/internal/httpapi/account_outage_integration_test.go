package httpapi

import (
	"bytes"
	"log"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func operatorLog(t *testing.T) *bytes.Buffer {
	t.Helper()
	var lines bytes.Buffer
	before := log.Writer()
	log.SetOutput(&lines)
	t.Cleanup(func() { log.SetOutput(before) })
	return &lines
}

// The app spends a secret that works once only after this answer.
func TestPingNeedsTheDatabaseIntegration(t *testing.T) {
	f := accountSurface(t)
	ping := func() int {
		out := httptest.NewRecorder()
		f.handler.ServeHTTP(out, httptest.NewRequest("GET", "/api/v1/ping", nil))
		return out.Code
	}
	if code := ping(); code != http.StatusOK {
		t.Fatal(code)
	}
	f.pool.Close()
	if code := ping(); code != http.StatusServiceUnavailable {
		t.Fatal("without a database the ping answers", code)
	}
}

func TestEveryOutageTellsTheOperatorIntegration(t *testing.T) {
	f := accountSurface(t)
	pair := f.enterWithGoogle("sub-1", "n1")
	lines := operatorLog(t)
	f.call("POST", "sessions/google", googleBody("down", "n2"), "", 503)
	f.call("POST", "sessions/google", googleBody("forged", "n2"), "", 401)
	f.sql(`ALTER TABLE users RENAME TO unavailable`)
	for range 20 {
		f.call("GET", "profile", "", pair.Access, 503)
	}
	f.call("DELETE", "sessions/current", "", pair.Access, 503)
	f.call("POST", "sessions/google", googleBody("sub-2", "n3"), "", 503)
	got := lines.String()
	for _, want := range []string{"POST /api/v1/account/sessions/google: google", "GET /api/v1/account/profile: database", "SQLSTATE 42P01", "DELETE /api/v1/account/sessions/current: database"} {
		if !strings.Contains(got, want) {
			t.Errorf("the log does not say %q:\n%s", want, got)
		}
	}
	if n := strings.Count(got, "GET /api/v1/account/profile"); n != 1 {
		t.Errorf("one failure filled %d lines", n)
	}
	for _, secret := range []string{"sub-", "forged", "@example.test", pair.Access, pair.User, "Fixture"} {
		if strings.Contains(got, secret) {
			t.Errorf("the log holds %q:\n%s", secret, got)
		}
	}
}
