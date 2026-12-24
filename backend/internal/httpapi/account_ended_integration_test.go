package httpapi

import (
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"vault/internal/service/account"
)

const (
	suspend    = `UPDATE users SET panel_active=false`
	endSession = `UPDATE account_device_sessions SET revoked_at=clock_timestamp(),revoke_reason='logout'`
)

// refusal is the stable code of an answer that must be 401.
func (f accountFixture) refusal(method, path, body, token string) string {
	f.t.Helper()
	r := httptest.NewRequest(method, "http://localhost/api/v1/account"+path, strings.NewReader(body)).WithContext(f.ctx)
	r.Header.Set("Content-Type", "application/json")
	if token != "" {
		r.Header.Set("Authorization", "Bearer "+token)
	}
	out := httptest.NewRecorder()
	f.handler.ServeHTTP(out, r)
	if out.Code != 401 {
		f.t.Errorf("%s %s answered %d", method, path, out.Code)
	}
	return out.Body.String()
}

func (f accountFixture) renewal(pair account.DevicePair) string {
	device := f.text(`SELECT COALESCE((SELECT device_id::text FROM account_device_sessions WHERE id=$1),gen_random_uuid()::text)`, pair.ID)
	return `{"refresh_token":"` + pair.Refresh + `","device_id":"` + device + `"}`
}

// After a lost answer the app asks to renew. Only the neutral code may mean that
// the account no longer exists.
func TestOnlyAnEndedSessionSaysSoIntegration(t *testing.T) {
	f := accountSurface(t)
	const ended, neutral = `"code":"session_ended"`, `"code":"authentication_required"`
	for name, change := range map[string]string{
		"ended in another phone": endSession, "suspended": suspend, "changed e-mail": `UPDATE users SET email='moved@example.test' WHERE deleted_at IS NULL`,
		"past its deadline": `UPDATE account_device_sessions SET created_at=created_at-interval '31 days',expires_at=expires_at-interval '31 days'`,
	} {
		pair := f.enterWithGoogle("sub-1", name)
		request := f.renewal(pair)
		f.sql(change)
		if got := f.refusal("POST", "/sessions/refresh", request, ""); !strings.Contains(got, ended) {
			t.Errorf("%s: %s", name, got)
		}
		f.sql(`UPDATE users SET panel_active=true WHERE deleted_at IS NULL`)
	}
	pair := f.enterWithGoogle("sub-1", "used twice")
	request := f.renewal(pair)
	f.call("POST", "sessions/refresh", request, "", 200)
	if got := f.refusal("POST", "/sessions/refresh", request, ""); !strings.Contains(got, ended) {
		t.Error("a secret used twice:", got)
	}
	pair = f.enterWithGoogle("sub-1", "deleted")
	request = f.renewal(pair)
	if code := f.from("203.0.113.7", "DELETE", "", "", pair.Access); code != 204 {
		t.Fatal(code)
	}
	for name, body := range map[string]string{"deleted": request, "unknown": `{"refresh_token":"bad","device_id":"bad"}`} {
		if got := f.refusal("POST", "/sessions/refresh", body, ""); !strings.Contains(got, neutral) {
			t.Errorf("%s: %s", name, got)
		}
	}
}

// The request was let in, and what let it in ended while it waited for the User.
func TestDeletionNeedsTheSessionThatAskedIntegration(t *testing.T) {
	for name, change := range map[string]string{"suspended": suspend, "session ended": endSession} {
		f := accountSurface(t)
		pair := f.enterWithGoogle("sub-1", "n1")
		end, err := f.pool.Begin(f.ctx)
		if err != nil {
			t.Fatal(err)
		}
		if _, err := end.Exec(f.ctx, `SELECT 1 FROM users FOR UPDATE`); err != nil {
			t.Fatal(err)
		}
		answer := make(chan string, 1)
		go func() { answer <- f.refusal("DELETE", "", "", pair.Access) }()
		for waiting := "false"; waiting != "true"; time.Sleep(10 * time.Millisecond) {
			waiting = f.text(`SELECT EXISTS(SELECT 1 FROM pg_stat_activity WHERE datname=current_database() AND wait_event_type='Lock')::text`)
		}
		if _, err := end.Exec(f.ctx, change); err != nil {
			t.Fatal(err)
		}
		if err := end.Commit(f.ctx); err != nil {
			t.Fatal(err)
		}
		if got := <-answer; !strings.Contains(got, "session_ended") {
			t.Errorf("%s: the deletion answered %s", name, got)
		}
		if f.text(`SELECT count(*)::text FROM users WHERE deleted_at IS NOT NULL`) != "0" {
			t.Errorf("%s: the account was deleted", name)
		}
	}
}
