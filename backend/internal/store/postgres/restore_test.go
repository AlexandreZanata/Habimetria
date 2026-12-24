package postgres_test

import (
	"testing"

	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"

	"github.com/jackc/pgx/v5"
)

// pg_restore creates each table with its CHECKs and loads the rows with an empty
// search_path, before foreign keys and triggers. This does the same with every
// table, so that no rule added later makes a backup useless.
func TestEveryTableCanBeRestoredIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	if _, err := pool.Exec(ctx, `INSERT INTO users(email,display_name) VALUES('one@example.test','One');
		INSERT INTO users(id,email,panel_active,deleted_at) SELECT g,('deleted-'||g||'@deleted.invalid'),false,now() FROM gen_random_uuid() g;
		INSERT INTO account_google_identities(google_sub,user_id) SELECT 'sub-1',id FROM users WHERE deleted_at IS NULL;
		INSERT INTO account_access_records(user_id,source,kind) SELECT id,'192.0.2.1','entry' FROM users;
		INSERT INTO panel_audit(actor_id,event) SELECT id,'account_deleted' FROM users;
		INSERT INTO panel_audit(actor_id,event,operation_id,reason_code,before_role,after_role,before_permissions,after_permissions)
			SELECT id,'permissions_updated',gen_random_uuid(),'access_review','support','support','{}','{accounts.read}' FROM users`); err != nil {
		t.Fatal(err)
	}
	rows, err := pool.Query(ctx, `SELECT quote_ident(tablename) FROM pg_tables WHERE schemaname='public' ORDER BY 1`)
	if err != nil {
		t.Fatal(err)
	}
	tables, err := pgx.CollectRows(rows, pgx.RowTo[string])
	if err != nil || len(tables) < 20 {
		t.Fatal("tables not listed", len(tables), err)
	}
	for _, table := range tables {
		err := pgx.BeginFunc(ctx, pool, func(tx pgx.Tx) error {
			if _, err := tx.Exec(ctx, `CREATE TABLE public.restored (LIKE public.`+table+` INCLUDING CONSTRAINTS);
				SET LOCAL search_path = ''; INSERT INTO public.restored SELECT * FROM public.`+table); err != nil {
				return err
			}
			_, err := tx.Exec(ctx, `DROP TABLE public.restored`)
			return err
		})
		if err != nil {
			t.Errorf("a copy of %s does not come back: %v", table, err)
		}
	}
}
