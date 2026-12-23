package httpapi

import (
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

func TestGoogleEntryAPIIntegration(t *testing.T) {
	f := accountSurface(t)
	pair := f.enterWithGoogle("sub-1", "n1")
	if out := f.call("GET", "profile", "", pair.Access, 200); !strings.Contains(out.Body.String(), "sub-1@example.test") {
		t.Fatal("wrong profile")
	}
	for name, refusal := range map[string]struct {
		body   string
		status int
		code   string
	}{
		"used token":    {googleBody("sub-1", "n1"), 401, "authentication_required"},
		"rejected":      {googleBody("forged", "n2"), 401, "authentication_required"},
		"Google down":   {googleBody("down", "n2"), 503, "verification_unavailable"},
		"no device":     {`{"id_token":"sub-1","nonce":"n2"}`, 400, "invalid_request"},
		"bad device":    {`{"id_token":"sub-1","nonce":"n2","device":{"id":"bad","platform":"android","label":"x"}}`, 400, "invalid_request"},
		"unknown field": {`{"id_token":"sub-1","nonce":"n2","email":"x@example.test"}`, 400, "invalid_request"},
	} {
		out := f.call("POST", "sessions/google", refusal.body, "", refusal.status)
		if !strings.Contains(out.Body.String(), refusal.code) {
			t.Errorf("%s: %s", name, out.Body)
		}
	}
	f.call("POST", "sessions/google", googleBody("sub-1", "n2"), pair.Access, 403)
	f.sql(`INSERT INTO users(email) VALUES('sub-2@example.test')`)
	if out := f.call("POST", "sessions/google", googleBody("sub-2", "n3"), "", 409); !strings.Contains(out.Body.String(), "email_in_use") {
		t.Fatal(out.Body)
	}
	f.sql(`ALTER TABLE account_google_identities RENAME TO unavailable`)
	out := f.call("POST", "sessions/google", googleBody("sub-1", "n4"), "", 503)
	if strings.Contains(out.Body.String(), "account_google") {
		t.Fatal("the failure names the database")
	}
}

func TestGoogleEntryWithoutConfigurationIntegration(t *testing.T) {
	f := accountSetup(t)
	f.call("POST", "sessions/google", googleBody("sub-1", "n1"), "", 503)
}

func TestAccountDeletionAPIIntegration(t *testing.T) {
	f := accountSurface(t)
	one, other := f.enterWithGoogle("sub-1", "n1"), f.enterWithGoogle("sub-2", "n2")
	if code := f.from("203.0.113.7", "DELETE", "", "", "invalid"); code != 401 {
		t.Fatal("deletion without a session:", code)
	}
	if _, err := f.pool.Exec(f.ctx, `INSERT INTO properties(owner_user_id,address) VALUES($1,'Fixture')`, one.User); err != nil {
		t.Fatal(err)
	}
	r := httptest.NewRequest("DELETE", "http://localhost/api/v1/account", nil).WithContext(f.ctx)
	r.Header.Set("Authorization", "Bearer "+one.Access)
	out := httptest.NewRecorder()
	f.handler.ServeHTTP(out, r)
	if out.Code != 409 || !strings.Contains(out.Body.String(), "hosted_data") {
		t.Fatal(out.Code, out.Body)
	}
	f.sql(`DELETE FROM properties`)
	if code := f.from("2001:db8:1:2:3:4:5:6", "DELETE", "", "", one.Access); code != 204 {
		t.Fatal(code)
	}
	// The whole address, not the /64 that the limits count.
	var source string
	if err := f.pool.QueryRow(f.ctx, `SELECT host(source) FROM account_access_records WHERE kind='deletion'`).Scan(&source); err != nil || source != "2001:db8:1:2:3:4:5:6" {
		t.Fatal(source, err)
	}
	for path, method := range map[string]string{"": "DELETE", "/profile": "GET", "/sessions": "GET"} {
		if code := f.from("203.0.113.7", method, path, "", one.Access); code != 401 {
			t.Errorf("%s %s after the deletion: %d", method, path, code)
		}
	}
	f.call("GET", "profile", "", other.Access, 200)
	f.sql(`ALTER TABLE panel_audit RENAME TO unavailable`)
	if code := f.from("203.0.113.7", "DELETE", "", "", other.Access); code != 503 {
		t.Fatal(code)
	}
	f.sql(`ALTER TABLE unavailable RENAME TO panel_audit`)
	f.call("GET", "profile", "", other.Access, 200)
}

// The account ends after the request was let in and before it left.
func TestLeavingAnUnusableSessionIsNotAnOutageIntegration(t *testing.T) {
	f := accountSurface(t)
	pair := f.enterWithGoogle("sub-1", "n1")
	end, err := f.pool.Begin(f.ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = end.Rollback(f.ctx) }()
	if _, err := end.Exec(f.ctx, `SELECT 1 FROM users FOR UPDATE`); err != nil {
		t.Fatal(err)
	}
	left := make(chan int, 1)
	go func() { left <- f.from("203.0.113.7", "DELETE", "/sessions/current", "", pair.Access) }()
	for waiting := false; !waiting; time.Sleep(10 * time.Millisecond) {
		if err := f.pool.QueryRow(f.ctx, `SELECT EXISTS(SELECT 1 FROM pg_stat_activity WHERE datname=current_database() AND wait_event_type='Lock')`).Scan(&waiting); err != nil {
			t.Fatal(err)
		}
	}
	if _, err := end.Exec(f.ctx, `UPDATE users SET panel_active=false`); err != nil {
		t.Fatal(err)
	}
	if err := end.Commit(f.ctx); err != nil {
		t.Fatal(err)
	}
	if code := <-left; code != 204 {
		t.Fatal("leaving an ended session answered", code)
	}
}

func TestAttemptsCountByTheAddressBehindTheProxyIntegration(t *testing.T) {
	f := accountSurface(t)
	attempt := func(source string) int {
		return f.from(source, "POST", "/sessions/google", googleBody("forged", "n"), "")
	}
	for range 150 {
		if code := attempt("2001:db8:1:2::1"); code != 401 {
			t.Fatal(code)
		}
	}
	if code := attempt("2001:db8:1:2:ffff::9"); code != 429 {
		t.Error("another address of the same /64 has its own limit:", code)
	}
	if code := attempt("2001:db8:1:3::1"); code != 401 {
		t.Error("one source used the limit of everybody behind the proxy:", code)
	}
}
