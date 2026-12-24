package main

import (
	"bytes"
	"context"
	"io"
	"os"
	"path/filepath"
	"strings"
	"testing"

	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"

	"github.com/jackc/pgx/v5/pgxpool"
)

type fixture struct {
	t    *testing.T
	ctx  context.Context
	pool *pgxpool.Pool
}

func setup(t *testing.T) fixture {
	t.Helper()
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	t.Setenv("DATABASE_URL", testutil.DatabaseDSN(pool))
	return fixture{t, ctx, pool}
}

// run is the command as the operator uses it.
func (f fixture) run(code int, args ...string) (output, problems string) {
	f.t.Helper()
	var out, errs bytes.Buffer
	if got := run(f.ctx, args, &out, &errs); got != code {
		f.t.Fatalf("%v: exit %d, want %d: %s%s", args, got, code, &out, &errs)
	}
	return out.String(), errs.String()
}

func (f fixture) text(query string, args ...any) string {
	f.t.Helper()
	var s string
	if err := f.pool.QueryRow(f.ctx, query, args...).Scan(&s); err != nil {
		f.t.Fatal(err)
	}
	return s
}

// google creates a User of Google last seen this many months ago.
func (f fixture) google(name string, months int) string {
	f.t.Helper()
	return f.text(`WITH u AS (INSERT INTO users(email,display_name) VALUES($1||'@example.test','Person '||$1) RETURNING id)
		INSERT INTO account_google_identities(google_sub,user_id,last_seen_at) SELECT $1,id,now()-make_interval(months=>$2) FROM u RETURNING user_id::text`, name, months)
}

func TestInvalidOptions(t *testing.T) {
	t.Setenv("DATABASE_URL", "")
	for _, args := range [][]string{{}, {"unknown"}, {"find"}, {"find", "one@example.test"}, {"find", "-email", ""}, {"erase"}, {"erase", "-id", "one@example.test"}, {"export"}, {"export", "-id", "one@example.test"},
		{"erase", "-email", "one@example.test"}, {"inactive"}, {"inactive", "-months", "0"}, {"inactive", "-months", "-1"}, {"inactive", "-months", "x"},
		{"deleted", "extra"}, {"replay"}, {"replay", "-file", ""}} {
		var output, problems bytes.Buffer
		if code := run(t.Context(), args, &output, &problems); code != exitUsage || output.Len() != 0 || !strings.Contains(problems.String(), "usage:") {
			t.Errorf("%v: exit %d, %s%s", args, code, &output, &problems)
		}
	}
	for _, database := range []string{"postgres://private-user:private-secret@localhost:bad/database", ""} {
		t.Setenv("DATABASE_URL", database)
		var problems bytes.Buffer
		if code := run(t.Context(), []string{"deleted"}, io.Discard, &problems); code != exitFailed || strings.Contains(problems.String(), "private") || problems.Len() == 0 {
			t.Errorf("unavailable database: exit %d, %s", code, &problems)
		}
	}
}

func TestFindAndEraseIntegration(t *testing.T) {
	f := setup(t)
	one, hosted := f.google("one", 1), f.google("hosted", 1)
	staff := f.text(`INSERT INTO users(email,panel_role) VALUES('support@example.test','support') RETURNING id::text`)
	f.text(`INSERT INTO properties(owner_user_id,address) VALUES($1,'Fixture') RETURNING id::text`, hosted)
	for email, want := range map[string][]string{
		"ONE@example.test":     {one, "active", f.text(`SELECT to_char(last_seen_at AT TIME ZONE 'UTC','YYYY-MM-DD"T"HH24:MI:SS"Z"') FROM account_google_identities WHERE google_sub='one'`)},
		"hosted@example.test":  {hosted, "owns hosted properties"},
		"support@example.test": {staff, "team account", "last access: unknown"},
	} {
		output, _ := f.run(exitDone, "find", "-email", email)
		for _, text := range want {
			if !strings.Contains(output, text) {
				t.Errorf("find %s does not say %q:\n%s", email, text, output)
			}
		}
	}
	f.run(exitRefused, "find", "-email", "nobody@example.test")
	for _, id := range []string{staff, hosted, testutil.ID(1)} {
		if output, _ := f.run(exitRefused, "erase", "-id", id); output != "" {
			t.Errorf("a refusal printed %q", output)
		}
	}
	output, problems := f.run(exitDone, "erase", "-id", strings.ToUpper(one))
	if output != "erased: 1\n" || problems != "" {
		t.Errorf("%q %q", output, problems)
	}
	f.run(exitRefused, "erase", "-id", one)
	f.run(exitRefused, "find", "-email", "one@example.test")
	if got := f.text(`SELECT string_agg(id::text,',') FROM users WHERE deleted_at IS NOT NULL`); got != one {
		t.Errorf("erased %s", got)
	}
}

func TestInactiveIntegration(t *testing.T) {
	f := setup(t)
	old, recent, hosted := f.google("old", 25), f.google("recent", 23), f.google("hosted", 30)
	f.text(`INSERT INTO properties(owner_user_id,address) VALUES($1,'Fixture') RETURNING id::text`, hosted)
	f.text(`INSERT INTO account_access_records(occurred_at,user_id,source,kind) VALUES(now()-interval '7 months',$1,'192.0.2.1','entry') RETURNING kind`, recent)
	output, _ := f.run(exitRefused, "inactive", "-months", "24")
	if output != "erased: 1\nalready erased: 0\nabsent: 0\nkept: 1\nkept id: "+hosted+"\n" {
		t.Errorf("%s", output)
	}
	if got := f.text(`SELECT string_agg(id::text,',') FROM users WHERE deleted_at IS NOT NULL`); got != old {
		t.Errorf("erased %s", got)
	}
	if f.text(`SELECT count(*)::text FROM account_access_records`) != "0" {
		t.Error("an access record older than six months stayed")
	}
	if _, err := f.pool.Exec(f.ctx, `DELETE FROM properties`); err != nil {
		t.Fatal(err)
	}
	f.run(exitDone, "inactive", "-months", "24")
	if output, _ := f.run(exitDone, "inactive", "-months", "24"); !strings.HasPrefix(output, "erased: 0\n") {
		t.Error("a second run found work:", output)
	}
}

func file(t *testing.T, content string) string {
	t.Helper()
	path := filepath.Join(t.TempDir(), "deleted")
	if err := os.WriteFile(path, []byte(content), 0600); err != nil {
		t.Fatal(err)
	}
	return path
}
