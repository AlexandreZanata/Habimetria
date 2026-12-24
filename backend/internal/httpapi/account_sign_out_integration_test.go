package httpapi

import "testing"

func (f accountFixture) text(query string, args ...any) string {
	f.t.Helper()
	var s string
	if err := f.pool.QueryRow(f.ctx, query, args...).Scan(&s); err != nil {
		f.t.Fatal(err)
	}
	return s
}

// The app signs out with the id of its own session, others may use "current".
func TestEverySignOutIsRecordedOnceIntegration(t *testing.T) {
	f := accountSurface(t)
	one, other := f.enterWithGoogle("sub-1", "n1"), f.enterWithGoogle("sub-1", "n2")
	leave := func(source, path, token string) {
		t.Helper()
		if code := f.from(source, "DELETE", "/sessions/"+path, "", token); code != 204 {
			t.Fatal(path, code)
		}
	}
	leave("203.0.113.7", other.ID, one.Access)
	leave("203.0.113.70", other.ID, one.Access) // Already ended: nothing happened.
	leave("203.0.113.8", one.ID, one.Access)
	leave("203.0.113.9", "current", f.enterWithGoogle("sub-1", "n3").Access)
	late, last := f.enterWithGoogle("sub-1", "n4"), f.enterWithGoogle("sub-1", "n5")
	if _, err := f.pool.Exec(f.ctx, `UPDATE account_device_sessions SET created_at=created_at-interval '31 days',expires_at=expires_at-interval '31 days' WHERE id=$1`, late.ID); err != nil {
		t.Fatal(err)
	}
	leave("203.0.113.90", late.ID, last.Access) // Its deadline ended it before.
	if got := f.text(`SELECT string_agg(host(source),' ' ORDER BY id) FROM account_access_records WHERE kind='sign_out'`); got != "203.0.113.7 203.0.113.8 203.0.113.9" {
		t.Error("sign-outs recorded from", got)
	}
	if f.text(`SELECT count(DISTINCT user_id)::text FROM account_access_records`) != "1" {
		t.Error("a sign-out belongs to somebody else")
	}
}
