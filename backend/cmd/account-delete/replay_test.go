package main

import (
	"bytes"
	"io"
	"strings"
	"testing"

	"vault/internal/testutil"
)

func TestReplayAfterARestoreIntegration(t *testing.T) {
	f := setup(t)
	one, two, hosted := f.google("one", 1), f.google("two", 1), f.google("hosted", 1)
	f.run(exitDone, "erase", "-id", one)
	f.run(exitDone, "erase", "-id", two)
	list, _ := f.run(exitDone, "deleted")
	if lines := strings.Split(strings.TrimSpace(list), "\n"); len(lines) != 2 || !strings.HasPrefix(lines[0], one+" ") || strings.Contains(list, "@") {
		t.Fatalf("deleted printed %q", list)
	}
	instant := f.text(`SELECT deleted_at::text FROM users WHERE id=$1`, one)

	// The copy from before both deletions, and one User created after it.
	restored := setup(t)
	for _, u := range []struct{ id, name string }{{one, "one"}, {hosted, "hosted"}} {
		restored.text(`WITH u AS (INSERT INTO users(id,email,display_name) VALUES($1,$2||'@example.test',$2) RETURNING id)
			INSERT INTO account_google_identities(google_sub,user_id) SELECT $2,id FROM u RETURNING google_sub`, u.id, u.name)
	}
	path := file(t, list)
	output, _ := restored.run(exitDone, "replay", "-file", path)
	if output != "erased: 1\nalready erased: 0\nabsent: 1\nkept: 0\n" {
		t.Errorf("%s", output)
	}
	if got := restored.text(`SELECT deleted_at::text FROM users WHERE id=$1 AND email='deleted-'||id||'@deleted.invalid'`, one); got != instant {
		t.Errorf("replayed at %s, deleted at %s", got, instant)
	}
	if restored.text(`SELECT count(*)::text FROM users WHERE deleted_at IS NULL`) != "1" {
		t.Error("the replay reached a User outside the file")
	}
	if output, _ = restored.run(exitDone, "replay", "-file", path); !strings.HasPrefix(output, "erased: 0\nalready erased: 1\n") {
		t.Errorf("the second replay was not harmless: %s", output)
	}

	restored.text(`INSERT INTO properties(owner_user_id,address) VALUES($1,'Fixture') RETURNING id::text`, hosted)
	output, _ = restored.run(exitRefused, "replay", "-file", file(t, hosted+" 2026-01-02T03:04:05Z\n"))
	if !strings.Contains(output, "kept id: "+hosted) {
		t.Errorf("a kept account is not named: %s", output)
	}
}

func TestReplayRefusesABadFileIntegration(t *testing.T) {
	f := setup(t)
	one := f.google("one", 1)
	good := one + " 2026-01-02T03:04:05Z\n"
	for name, content := range map[string]string{
		"empty":        "",
		"cut line":     good + testutil.ID(2) + " 2026-01-",
		"no instant":   good + testutil.ID(2) + "\n",
		"not an id":    good + "one@example.test 2026-01-02T03:04:05Z\n",
		"blank line":   good + "\n",
		"extra column": good + testutil.ID(2) + " 2026-01-02T03:04:05Z x\n",
	} {
		if output, problems := f.run(exitFailed, "replay", "-file", file(t, content)); output != "" || strings.Contains(problems, "@") {
			t.Errorf("%s: %q %q", name, output, problems)
		}
	}
	f.run(exitFailed, "replay", "-file", t.TempDir())
	if f.text(`SELECT count(*)::text FROM users WHERE deleted_at IS NOT NULL`) != "0" {
		t.Error("a bad file erased somebody")
	}
	f.run(exitDone, "replay", "-file", file(t, good))
}

// The restored copy may come from before accounts with Google existed.
func TestReplayBringsAnOldCopyToThisVersionIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	t.Setenv("DATABASE_URL", testutil.DatabaseDSN(pool))
	f := fixture{t, ctx, pool}
	output, _ := f.run(exitDone, "replay", "-file", file(t, testutil.ID(1)+" 2026-01-02T03:04:05Z\n"))
	if !strings.Contains(output, "absent: 1\n") {
		t.Errorf("%s", output)
	}
}

func TestFailuresAreNotSuccessIntegration(t *testing.T) {
	f := setup(t)
	one := f.google("one", 30)
	var problems bytes.Buffer
	if code := run(f.ctx, []string{"inactive", "-months", "40"}, closedOutput{}, &problems); code != exitFailed {
		t.Error("lost output reported as done:", code)
	}
	if _, err := f.pool.Exec(f.ctx, `ALTER TABLE panel_audit RENAME TO unavailable`); err != nil {
		t.Fatal(err)
	}
	for _, args := range [][]string{{"erase", "-id", one}, {"inactive", "-months", "24"}, {"replay", "-file", file(t, one+" 2026-01-02T03:04:05Z\n")}, {"find", "-email", "one@example.test"}} {
		if _, problems := f.run(exitFailed, args...); strings.Contains(problems, "panel_audit") || strings.Contains(problems, "SQLSTATE") {
			t.Errorf("%v prints the database error: %s", args, problems)
		}
	}
	if f.text(`SELECT count(*)::text FROM users WHERE deleted_at IS NOT NULL`) != "0" {
		t.Error("a failed deletion left the User half deleted")
	}
}

type closedOutput struct{}

func (closedOutput) Write([]byte) (int, error) { return 0, io.ErrClosedPipe }
