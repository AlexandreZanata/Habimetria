package postgres_test

import (
	"errors"
	"testing"

	"vault/internal/store/postgres"
)

// withGoogle adds one User of Google and one deleted User to the fixture.
func (f policyFixture) withGoogle(t *testing.T) {
	t.Helper()
	for _, key := range []string{"google", "deleted"} {
		var id string
		if err := f.pool.QueryRow(f.ctx, `WITH u AS (INSERT INTO users(email,display_name) VALUES($1,$2) RETURNING id)
			INSERT INTO account_google_identities(google_sub,user_id) SELECT $2,id FROM u RETURNING user_id::text`, key+"@example.test", key).Scan(&id); err != nil {
			t.Fatal(err)
		}
		f.ids[key] = id
	}
	if err := postgres.NewAccountStore(f.pool).EraseAccount(f.ctx, postgres.AccountErasure{User: f.ids["deleted"]}); err != nil {
		t.Fatal(err)
	}
}

func TestStaffCannotTurnAGoogleUserIntoAnotherKindIntegration(t *testing.T) {
	f := newPolicyFixture(t)
	f.withGoogle(t)
	if err := f.store.UpdateAccount(f.ctx, f.ids["primary"], f.ids["google"], "support", true, "access_review"); !errors.Is(err, postgres.ErrPanelDenied) {
		t.Error("a Google User got a staff role", err)
	}
	if err := f.store.Reissue(f.ctx, f.ids["primary"], f.ids["google"], make([]byte, 32)); !errors.Is(err, postgres.ErrPanelDenied) {
		t.Error("a Google User got an activation link", err)
	}
	if err := f.store.UpdateAccount(f.ctx, f.ids["primary"], f.ids["google"], "user", false, "security_response"); err != nil {
		t.Error("a Google User cannot be suspended", err)
	}
	if _, err := f.pool.Exec(f.ctx, `UPDATE users SET panel_primary=false WHERE panel_primary`); err != nil {
		t.Fatal(err)
	}
	if err := f.store.Bootstrap(f.ctx, "google@example.test", "Owner", make([]byte, 32)); !errors.Is(err, postgres.ErrPanelEmailTaken) {
		t.Error("the owner took the e-mail of a Google User", err)
	}
	if err := f.store.Bootstrap(f.ctx, "user@example.test", "Owner", make([]byte, 32)); err != nil {
		t.Error("the owner cannot take the e-mail of another kind of User", err)
	}
}

func TestDeletedUserIsNobodyToStaffIntegration(t *testing.T) {
	f := newPolicyFixture(t)
	metrics := func() int {
		m, err := f.store.Metrics(f.ctx, postgres.PanelActor{PanelAccount: postgres.PanelAccount{Active: true, Role: "owner"}}, true)
		if err != nil || m.Accounts == nil {
			t.Fatal(err)
		}
		return *m.Accounts
	}
	before := metrics()
	f.withGoogle(t)
	if got := metrics(); got != before+1 {
		t.Errorf("%d accounts counted, want %d", got, before+1)
	}
	for _, search := range []string{"", "deleted", f.ids["deleted"]} {
		list, err := f.store.Accounts(f.ctx, false, search, 0)
		if err != nil {
			t.Fatal(err)
		}
		for _, a := range list {
			if a.ID == f.ids["deleted"] {
				t.Errorf("search %q shows a deleted User", search)
			}
			if a.Google != (a.ID == f.ids["google"]) {
				t.Errorf("wrong kind for %s", a.Email)
			}
		}
	}
	if err := f.store.UpdateAccount(f.ctx, f.ids["primary"], f.ids["deleted"], "user", true, "access_review"); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("staff reached a deleted User", err)
	}
	if err := f.store.Reissue(f.ctx, f.ids["primary"], f.ids["deleted"], make([]byte, 32)); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("a deleted User got a link", err)
	}
	if err := f.store.UpdateProfile(f.ctx, f.ids["deleted"], "Back"); !errors.Is(err, postgres.ErrPanelDenied) {
		t.Error("a deleted User got a name", err)
	}
	if _, _, err := f.store.Credential(f.ctx, "deleted-"+f.ids["deleted"]+"@deleted.invalid"); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("a deleted User has a credential", err)
	}
	if err := f.store.CreateOwnedProperty(f.ctx, f.ids["deleted"], "Fixture"); !errors.Is(err, postgres.ErrPanelDenied) {
		t.Error("a deleted User got a Property", err)
	}
	accounts := postgres.NewAccountStore(f.pool)
	if _, err := accounts.FindAccount(f.ctx, "deleted-"+f.ids["deleted"]+"@deleted.invalid"); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("find returned a deleted User", err)
	}
	if _, err := accounts.ListDevices(f.ctx, f.ids["deleted"]); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("a deleted User lists devices", err)
	}
}

func TestExpiredCountersLeaveWithoutThePanelIntegration(t *testing.T) {
	f := newPolicyFixture(t)
	if _, err := f.pool.Exec(f.ctx, `INSERT INTO panel_login_limits(key_hash,attempts,expires_at)
		SELECT digest(n::text,'sha256'),1,now()+CASE WHEN n>120 THEN interval '1 minute' ELSE interval '-1 minute' END FROM generate_series(1,125) n`); err != nil {
		t.Fatal(err)
	}
	for _, want := range []int{26, 6} {
		if err := f.store.AllowLogin(f.ctx, make([]byte, 32), 10); err != nil {
			t.Fatal(err)
		}
		var rows int
		if err := f.pool.QueryRow(f.ctx, `SELECT count(*) FROM panel_login_limits`).Scan(&rows); err != nil || rows != want {
			t.Errorf("%d counters, want %d (%v)", rows, want, err)
		}
	}
}
