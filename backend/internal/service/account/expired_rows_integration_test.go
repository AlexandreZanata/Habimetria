package account_test

import "testing"

// A quiet service has no requests to take the expired rows away.
func TestDailyCareEndsEveryDeadlineIntegration(t *testing.T) {
	f := setup(t)
	entry := f.google(t, googleAccounts{"sub-1": person("one@example.test", "One"), "sub-2": person("two@example.test", "Two")})
	gone, kept := enter(t, f, entry, "sub-1", "n1", device()), enter(t, f, entry, "sub-2", "n2", device())
	auth, _ := f.authentication()
	if err := auth.Logout(f.ctx, holder(kept), address); err != nil {
		t.Fatal(err)
	}
	if err := f.deletion().ByHolder(f.ctx, holder(gone), address); err != nil {
		t.Fatal(err)
	}
	f.exec(t, `UPDATE account_device_sessions SET created_at=created_at-interval '31 days',expires_at=expires_at-interval '31 days';
		UPDATE account_access_records SET occurred_at=occurred_at-interval '7 months';
		UPDATE account_google_uses SET expires_at=now()-interval '11 minutes';
		INSERT INTO panel_login_limits(key_hash,attempts,expires_at) SELECT sha256(g::text::bytea),1,now() FROM generate_series(1,250) g`)
	if result, err := f.deletion().Unused(f.ctx, 24); err != nil || result.Erased != 0 {
		t.Fatal(result, err)
	}
	for _, table := range []string{"account_device_sessions", "account_access_records", "account_google_uses", "panel_login_limits"} {
		if n := f.count(t, `SELECT count(*) FROM `+table); n != 0 {
			t.Errorf("%s keeps %d expired rows", table, n)
		}
	}
	f.exec(t, `CREATE EXTENSION pageinspect`)
	former := func(table, trace string) int {
		return f.count(t, `SELECT count(*) FROM generate_series(0,pg_relation_size($1::text::regclass)/8192-1) page,
			heap_page_items(get_raw_page($1::text,page)) WHERE position(convert_to($2,'UTF8') in t_data)>0`, table, trace)
	}
	if n := former("users", "one@example.test") + former("account_google_identities", "sub-1"); n != 0 {
		t.Errorf("%d former versions of the deleted account stay in the files of the database", n)
	}
	if former("users", "two@example.test") == 0 {
		t.Error("this check does not find a row that exists")
	}
}
