package postgres_test

import (
	"testing"
	"testing/fstest"

	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"
)

func TestGoogleAccountsMigrationKeepsEveryUserIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	prefix := fstest.MapFS{}
	entries, err := migrations.FS.ReadDir(".")
	if err != nil {
		t.Fatal(err)
	}
	for _, entry := range entries {
		if entry.Name() < "0015" {
			data, err := migrations.FS.ReadFile(entry.Name())
			if err != nil {
				t.Fatal(err)
			}
			prefix[entry.Name()] = &fstest.MapFile{Data: data}
		}
	}
	if err := postgres.Apply(ctx, pool, prefix); err != nil {
		t.Fatal(err)
	}
	// Legacy, invited, enrolled, suspended, pending, verified, staff and owner,
	// with what already points to them.
	if _, err := pool.Exec(ctx, `INSERT INTO users(email) VALUES('legacy@example.test');
		INSERT INTO users(email,panel_managed) VALUES('invited@example.test',true);
		INSERT INTO users(email,panel_managed,panel_password) VALUES('enrolled@example.test',true,'\x01');
		INSERT INTO users(email,panel_managed,panel_password,panel_active) VALUES('suspended@example.test',true,'\x01',false);
		INSERT INTO users(email,panel_managed,panel_active,registration_started_at) VALUES('pending@example.test',true,false,now());
		INSERT INTO users(email,panel_managed,panel_password,registration_started_at,email_verified_at) VALUES('verified@example.test',true,'\x01',now(),now());
		INSERT INTO users(email,panel_managed,panel_password,panel_role) VALUES('support@example.test',true,'\x01','support');
		INSERT INTO users(email,panel_managed,panel_password,panel_role,panel_primary) VALUES('owner@example.test',true,'\x01','owner',true);
		INSERT INTO panel_audit(actor_id,event) SELECT id,'signed_in' FROM users;
		INSERT INTO account_device_sessions(id,user_id,device_id,platform,label) SELECT gen_random_uuid(),id,gen_random_uuid(),'android','fixture' FROM users WHERE email='enrolled@example.test'`); err != nil {
		t.Fatal(err)
	}
	const state = `SELECT (SELECT jsonb_agg(to_jsonb(u)-'deleted_at' ORDER BY id) FROM users u)::text||
		(SELECT jsonb_agg(to_jsonb(a) ORDER BY id) FROM panel_audit a)::text||(SELECT jsonb_agg(to_jsonb(s)) FROM account_device_sessions s)::text`
	var before, after string
	if err := pool.QueryRow(ctx, state).Scan(&before); err != nil {
		t.Fatal(err)
	}
	for range 2 {
		if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
			t.Fatal(err)
		}
	}
	if err := pool.QueryRow(ctx, state).Scan(&after); err != nil || before != after {
		t.Fatal("the migration changed existing Users", err)
	}
	var fabricated bool
	if err := pool.QueryRow(ctx, `SELECT EXISTS(SELECT 1 FROM users WHERE deleted_at IS NOT NULL) OR EXISTS(SELECT 1 FROM account_google_identities)
		OR EXISTS(SELECT 1 FROM account_access_records)`).Scan(&fabricated); err != nil || fabricated {
		t.Fatal("the migration invented a deletion, an identity or an access", err)
	}
	var user string
	if err := pool.QueryRow(ctx, `SELECT id::text FROM users WHERE email='legacy@example.test'`).Scan(&user); err != nil {
		t.Fatal(err)
	}
	const erase = `UPDATE users SET deleted_at=now(),panel_active=false,email=('deleted-'||id||'@deleted.invalid') WHERE id=$1`
	for name, statement := range map[string]string{
		"e-mail kept":     `UPDATE users SET deleted_at=now(),panel_active=false WHERE id=$1`,
		"still active":    `UPDATE users SET deleted_at=now(),email=('deleted-'||id||'@deleted.invalid') WHERE id=$1`,
		"name kept":       `UPDATE users SET deleted_at=now(),panel_active=false,display_name='x',email=('deleted-'||id||'@deleted.invalid') WHERE id=$1`,
		"bad subject":     `INSERT INTO account_google_identities(google_sub,user_id) VALUES('',$1)`,
		"bad digest":      `INSERT INTO account_google_uses(nonce_digest,expires_at) SELECT '\x01',now() WHERE $1::uuid IS NOT NULL`,
		"unknown access":  `INSERT INTO account_access_records(user_id,source,kind) VALUES($1,'192.0.2.1','visit')`,
		"access, no User": `INSERT INTO account_access_records(user_id,source,kind) SELECT gen_random_uuid(),'192.0.2.1','entry' WHERE $1::uuid IS NOT NULL`,
	} {
		if _, err := pool.Exec(ctx, statement, user); err == nil {
			t.Errorf("%s accepted", name)
		}
	}
	if _, err := pool.Exec(ctx, erase, user); err != nil {
		t.Fatal("a complete deletion was refused", err)
	}
	for _, statement := range []string{`UPDATE users SET panel_active=true WHERE id=$1`, `UPDATE users SET email='back@example.test' WHERE id=$1`,
		`UPDATE users SET display_name='Back' WHERE id=$1`, `UPDATE users SET panel_role='owner' WHERE id=$1`, `UPDATE users SET panel_password='\x01' WHERE id=$1`} {
		if _, err := pool.Exec(ctx, statement, user); err == nil {
			t.Error("a deleted User came back:", statement)
		}
	}
}
