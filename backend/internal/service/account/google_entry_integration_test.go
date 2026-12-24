package account_test

import (
	"errors"
	"testing"

	"vault/internal/service/account"
	"vault/internal/store/postgres"
)

func TestGoogleFirstAndLaterEntryIntegration(t *testing.T) {
	f := setup(t)
	accounts := googleAccounts{"sub-1": person("one@example.test", "Person One")}
	entry := f.google(t, accounts)
	auth, _ := f.authentication()
	d := device()
	first := enter(t, f, entry, "sub-1", "n1", d)
	actor, err := auth.Session(f.ctx, first.Access)
	if err != nil || actor.ID != first.User || actor.Email != "one@example.test" || actor.Name != "Person One" || !actor.Google || actor.Enrolled {
		t.Fatal("wrong User after the first entry", err)
	}
	if f.count(t, `SELECT count(*) FROM users WHERE NOT panel_managed AND panel_active AND panel_password IS NULL AND panel_role='user'
		AND registration_started_at IS NULL AND email_verified_at IS NULL`) != 1 {
		t.Fatal("the User of Google was created as another kind")
	}
	f.exec(t, `UPDATE account_google_identities SET last_seen_at=now()-interval '2 days'`)

	// Google knows the new name; a missing one says nothing.
	accounts["sub-1"] = person("one@example.test", "New Name")
	second := enter(t, f, entry, "sub-1", "n2", d)
	accounts["sub-1"] = person("one@example.test", "")
	third := enter(t, f, entry, "sub-1", "n3", device())
	if second.User != first.User || third.User != first.User || f.text(t, `SELECT display_name FROM users`) != "New Name" {
		t.Fatal("a later entry changed the User or lost the name")
	}
	if _, err := auth.Session(f.ctx, first.Access); !errors.Is(err, postgres.ErrNotFound) {
		t.Fatal("the same phone kept two sessions")
	}
	if f.count(t, `SELECT count(*) FROM account_google_identities WHERE last_seen_at>now()-interval '1 minute'`) != 1 {
		t.Fatal("the entry did not count as use")
	}
	f.exec(t, `UPDATE account_google_identities SET last_seen_at=now()-interval '2 days'`)
	next, err := auth.Refresh(f.ctx, second.Refresh, d.ID, address)
	if err != nil {
		t.Fatal("a name change ended a session", err)
	}
	if f.count(t, `SELECT count(*) FROM account_google_identities WHERE last_seen_at>now()-interval '1 minute'`) != 1 {
		t.Fatal("the renewal did not count as use")
	}
	if err := auth.Logout(f.ctx, holder(next), address); err != nil {
		t.Fatal(err)
	}
	if got := f.text(t, `SELECT string_agg(kind,',' ORDER BY id) FROM account_access_records WHERE source='192.0.2.1' AND user_id=$1`, first.User); got != "entry,entry,entry,renewal,sign_out" {
		t.Fatalf("access records: %s", got)
	}
	// The audit is never erased, so it must not keep the date of an entry.
	if n := f.count(t, `SELECT count(*) FROM panel_audit`); n != 0 {
		t.Errorf("entering left %d facts that outlive the access records", n)
	}
}

func TestGoogleEmailChangeAndConflictIntegration(t *testing.T) {
	f := setup(t)
	f.identity(t, "user") // user@example.test, with a password
	accounts := googleAccounts{"sub-1": person("one@example.test", "One"), "sub-2": person("USER@example.test", "Two")}
	entry := f.google(t, accounts)
	auth, _ := f.authentication()
	phone, tablet := device(), device()
	other := enter(t, f, entry, "sub-1", "n1", tablet)

	if _, err := entry.Enter(f.ctx, "sub-2", "n2", device(), address); !errors.Is(err, postgres.ErrEmailInUse) {
		t.Fatal("a new sub entered an existing User by e-mail", err)
	}
	if f.count(t, `SELECT count(*) FROM users`) != 2 || f.count(t, `SELECT count(*) FROM account_google_uses`) != 1 {
		t.Fatal("the refused entry left something behind")
	}
	// The address of a known User moved to one that somebody else has here.
	// Trying it would leave the address in the log of PostgreSQL.
	f.exec(t, `CREATE SEQUENCE tried; CREATE FUNCTION count_try() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN PERFORM nextval('tried'); RETURN NEW; END $$;
		CREATE TRIGGER count_try BEFORE UPDATE OF email ON users FOR EACH ROW EXECUTE FUNCTION count_try()`)
	accounts["sub-1"] = person("user@example.test", "One Again")
	enter(t, f, entry, "sub-1", "n3", phone)
	if f.text(t, `SELECT is_called::text FROM tried`) != "false" {
		t.Error("the taken address was sent to a write that PostgreSQL refuses and logs")
	}
	if f.text(t, `SELECT email::text||' '||display_name FROM users WHERE id=$1`, other.User) != "one@example.test One Again" {
		t.Fatal("the taken e-mail was not ignored alone")
	}
	if _, err := auth.Session(f.ctx, other.Access); err != nil {
		t.Fatal("an ignored e-mail ended a session", err)
	}
	accounts["sub-1"] = person("moved@example.test", "")
	moved := enter(t, f, entry, "sub-1", "n4", phone)
	if _, err := auth.Session(f.ctx, other.Access); !errors.Is(err, postgres.ErrNotFound) {
		t.Fatal("a changed e-mail kept the session of another phone")
	}
	if actor, err := auth.Session(f.ctx, moved.Access); err != nil || actor.Email != "moved@example.test" {
		t.Fatal("the entry that brought the e-mail lost its own session", err)
	}
}

func TestGoogleRefusalsWriteNothingIntegration(t *testing.T) {
	f := setup(t)
	accounts := googleAccounts{"sub-1": person("one@example.test", "One")}
	entry := f.google(t, accounts)
	enter(t, f, entry, "sub-1", "n1", device())
	accounts["sub-1"] = person("changed@example.test", "Changed")
	state := `SELECT (SELECT json_agg(u ORDER BY id) FROM users u)::text||(SELECT json_agg(s ORDER BY id) FROM account_device_sessions s)::text||
		(SELECT count(*) FROM account_google_uses)||(SELECT count(*) FROM account_access_records)||(SELECT count(*) FROM panel_audit)||(SELECT last_seen_at FROM account_google_identities)::text`

	before := f.text(t, state)
	for name, attempt := range map[string]struct {
		token, nonce string
		device       account.Device
		want         error
	}{
		"same token again": {"sub-1", "n1", device(), postgres.ErrNotFound},
		"rejected token":   {"unknown", "n2", device(), postgres.ErrNotFound},
		"bad device":       {"sub-1", "n2", account.Device{ID: "bad", Platform: "android", Label: "x"}, account.ErrInput},
	} {
		if _, err := entry.Enter(f.ctx, attempt.token, attempt.nonce, attempt.device, address); !errors.Is(err, attempt.want) {
			t.Errorf("%s: %v", name, err)
		}
	}
	if _, err := entry.Enter(f.ctx, "unavailable", "n2", device(), address); err == nil || errors.Is(err, postgres.ErrNotFound) {
		t.Error("Google out of reach looks like a refusal", err)
	}
	if f.text(t, state) != before {
		t.Fatal("a refused entry wrote something")
	}
	f.exec(t, `UPDATE users SET panel_active=false`)
	before = f.text(t, state)
	if _, err := entry.Enter(f.ctx, "sub-1", "n3", device(), address); !errors.Is(err, postgres.ErrNotFound) {
		t.Fatal("a suspended User entered", err)
	}
	if f.text(t, state) != before {
		t.Fatal("the entry of a suspended User wrote something")
	}
	f.exec(t, `UPDATE users SET panel_active=true,panel_role='support'`)
	if _, err := entry.Enter(f.ctx, "sub-1", "n4", device(), address); !errors.Is(err, postgres.ErrNotFound) {
		t.Fatal("a team User entered with Google", err)
	}
}
