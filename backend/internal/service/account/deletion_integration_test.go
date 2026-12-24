package account_test

import (
	"errors"
	"strings"
	"testing"

	"vault/internal/service/account"
	"vault/internal/store/postgres"
	"vault/internal/testutil"
)

func TestDeletionLeavesNothingPersonalIntegration(t *testing.T) {
	f := setup(t)
	accounts := googleAccounts{"sub-1": person("one@example.test", "Person One"), "sub-2": person("two@example.test", "Person Two")}
	entry := f.google(t, accounts)
	auth, _ := f.authentication()
	phone, tablet := device(), device()
	one := enter(t, f, entry, "sub-1", "n1", phone)
	other := enter(t, f, entry, "sub-1", "n2", tablet)
	kept := enter(t, f, entry, "sub-2", "n3", device())
	if err := f.deletion().ByHolder(f.ctx, holder(one), "2001:db8::7"); err != nil {
		t.Fatal(err)
	}
	if f.count(t, `SELECT count(*) FROM users WHERE id=$1 AND email='deleted-'||id::text||'@deleted.invalid' AND display_name=''
		AND NOT panel_active AND deleted_at BETWEEN now()-interval '1 minute' AND clock_timestamp()`, one.User) != 1 {
		t.Fatal("the row was not closed")
	}
	// Search every table for what identified the person.
	for _, table := range f.tables(t) {
		for _, trace := range []string{"one@example.test", "Person One", "sub-1"} {
			if f.count(t, `SELECT count(*) FROM `+table+` x WHERE position($1 in row_to_json(x)::text)>0`, trace) != 0 {
				t.Errorf("%s still holds %q", table, trace)
			}
		}
	}
	for _, pair := range []account.DevicePair{one, other} {
		if _, err := auth.Session(f.ctx, pair.Access); !errors.Is(err, postgres.ErrNotFound) {
			t.Error("a session survived the deletion")
		}
	}
	if _, err := auth.Refresh(f.ctx, one.Refresh, phone.ID, address); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("a deleted User renewed", err)
	}
	if err := auth.Logout(f.ctx, holder(one), address); err != nil {
		t.Error("leaving an ended session failed", err)
	}
	if got := f.text(t, `SELECT host(source)||' '||kind FROM account_access_records WHERE user_id=$1 ORDER BY id DESC LIMIT 1`, one.User); got != "2001:db8::7 deletion" {
		t.Errorf("last access record: %s", got)
	}
	if f.count(t, `SELECT count(*) FROM panel_audit WHERE event='account_deleted' AND actor_id=$1 AND subject_id=$1`, one.User) != 1 {
		t.Error("no audit fact")
	}
	if _, err := auth.Session(f.ctx, kept.Access); err != nil {
		t.Error("the deletion reached another User", err)
	}
	if err := f.deletion().ByHolder(f.ctx, holder(one), address); !errors.Is(err, postgres.ErrNotFound) {
		t.Error("a second deletion was not neutral", err)
	}
	again := enter(t, f, entry, "sub-1", "n4", phone)
	if again.User == one.User {
		t.Error("the same Google Account reopened the deleted User")
	}
}

func (f fixture) tables(t *testing.T) []string {
	t.Helper()
	return strings.Split(f.text(t, `SELECT string_agg(quote_ident(tablename),',') FROM pg_tables WHERE schemaname='public'`), ",")
}

// A User with a password has more tables to empty than one of Google.
func TestDeletionOfAPasswordAccountIntegration(t *testing.T) {
	f := setup(t)
	user, _ := f.identity(t, "user")
	auth, browser := f.authentication()
	loginDevice(t, f, auth, device())
	if _, err := auth.Login(f.ctx, "user@example.test", password, address); err != nil {
		t.Fatal(err)
	}
	if _, err := browser.Login(f.ctx, "user@example.test", password); err != nil {
		t.Fatal(err)
	}
	request, _ := f.recovery(t)
	if err := request.Request(f.ctx, "user@example.test", "192.0.2.31"); err != nil {
		t.Fatal(err)
	}
	if _, err := f.pool.Exec(f.ctx, `INSERT INTO panel_access_links(token_hash,user_id,expires_at) VALUES(decode(repeat('ab',32),'hex'),$1,now()+interval '1 day')`, user); err != nil {
		t.Fatal(err)
	}
	if err := f.deletion().ByOperator(f.ctx, user); err != nil {
		t.Fatal(err)
	}
	for _, column := range strings.Split(f.text(t, `SELECT string_agg(conrelid::regclass||' '||a.attname,',') FROM pg_constraint c
		JOIN pg_attribute a ON a.attrelid=c.conrelid AND a.attnum=ANY(c.conkey) WHERE c.contype='f' AND c.confrelid='users'::regclass`), ",") {
		table, name, _ := strings.Cut(column, " ")
		if table != "panel_audit" && table != "account_access_records" && f.count(t, `SELECT count(*) FROM `+table+` WHERE `+name+`=$1`, user) != 0 {
			t.Errorf("%s still points to the deleted User", column)
		}
	}
	if f.count(t, `SELECT count(*) FROM account_access_records WHERE kind='deletion'`) != 0 {
		t.Error("the act of the operator was recorded as an access of the person")
	}
}

func TestDeletionRefusalsIntegration(t *testing.T) {
	f := setup(t)
	user, _ := f.identity(t, "user")
	staff, _ := f.identity(t, "support")
	if _, err := f.pool.Exec(f.ctx, `INSERT INTO properties(owner_user_id,address) VALUES($1,'Fixture address')`, user); err != nil {
		t.Fatal(err)
	}
	mine, theirs := f.session(t, user), f.session(t, staff)
	users := `SELECT json_agg(u ORDER BY id)::text FROM users u`
	before := f.text(t, users)
	d := f.deletion()
	for name, refusal := range map[string]struct{ got, want error }{
		"hosted, holder":   {d.ByHolder(f.ctx, mine, address), postgres.ErrHostedData},
		"hosted, operator": {d.ByOperator(f.ctx, user), postgres.ErrHostedData},
		"staff, holder":    {d.ByHolder(f.ctx, theirs, address), postgres.ErrNotFound},
		"staff, operator":  {d.ByOperator(f.ctx, staff), postgres.ErrAccountStaff},
		"absent":           {d.ByOperator(f.ctx, testutil.ID(1)), postgres.ErrNotFound},
		"not an id":        {d.ByOperator(f.ctx, "one@example.test"), account.ErrInput},
	} {
		if !errors.Is(refusal.got, refusal.want) {
			t.Errorf("%s: %v", name, refusal.got)
		}
	}
	if err := d.ByHolder(f.ctx, mine, ""); err == nil {
		t.Error("a deletion without its access record")
	}
	if f.text(t, users) != before {
		t.Error("a refused deletion changed a User")
	}
	f.exec(t, `DELETE FROM properties; CREATE FUNCTION reject_audit() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'fixture'; END $$;
		CREATE TRIGGER reject_audit BEFORE INSERT ON panel_audit FOR EACH ROW EXECUTE FUNCTION reject_audit()`)
	if err := d.ByHolder(f.ctx, mine, address); err == nil || f.text(t, users) != before {
		t.Error("a deletion without its audit fact went half way", err)
	}
}

func TestAccessRecordsLastSixMonthsIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "")})
	user := enter(t, f, entry, "sub-1", "n1", device()).User
	insert := `INSERT INTO account_access_records(occurred_at,user_id,source,kind) SELECT now()-$2::interval,$1,'192.0.2.9','entry' FROM generate_series(1,$3::int)`
	for age, rows := range map[string]int{"6 months 1 hour": 250, "5 months 29 days": 1} {
		if _, err := f.pool.Exec(f.ctx, insert, user, age, rows); err != nil {
			t.Fatal(err)
		}
	}
	enter(t, f, entry, "sub-1", "n2", device())
	if n := f.count(t, `SELECT count(*) FROM account_access_records`); n != 153 {
		t.Fatalf("an entry left %d records, not a small batch less", n)
	}
	if result, err := f.deletion().Unused(f.ctx, 24); err != nil || result.Erased != 0 {
		t.Fatal(result, err)
	}
	if n := f.count(t, `SELECT count(*) FROM account_access_records WHERE occurred_at>now()-interval '6 months'`); n != 3 || f.count(t, `SELECT count(*) FROM account_access_records`) != 3 {
		t.Fatalf("%d records after the scheduled command", n)
	}
}
