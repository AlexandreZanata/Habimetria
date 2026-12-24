package main

import (
	"strings"
	"testing"
	"time"

	"vault/internal/testutil"
)

func TestExportIntegration(t *testing.T) {
	f := setup(t)
	one := f.google("one", 1)
	f.google("two", 1)
	f.text(`INSERT INTO account_device_sessions(id,user_id,device_id,platform,label,revoked_at,revoke_reason)
		VALUES(gen_random_uuid(),$1,gen_random_uuid(),'android','Phone left behind',now(),'logout') RETURNING label`, one)
	f.text(`INSERT INTO account_access_records(user_id,source,kind) VALUES($1,'203.0.113.7','sign_out') RETURNING kind`, one)
	output, _ := f.run(exitDone, "export", "-id", one)
	for _, want := range []string{one, "one@example.test", "Person one", `"identifier": "one"`, "Phone left behind", `"address": "203.0.113.7"`, `"kind": "sign_out"`} {
		if !strings.Contains(output, want) {
			t.Errorf("the export does not have %q:\n%s", want, output)
		}
	}
	if strings.Contains(output, "two") {
		t.Error("the export has data of somebody else")
	}
	f.run(exitDone, "erase", "-id", one)
	output, _ = f.run(exitDone, "export", "-id", one)
	if !strings.Contains(output, `"event": "account_deleted"`) || strings.Contains(output, "example.test") || strings.Contains(output, "Phone") {
		t.Errorf("after the deletion only what stays: %s", output)
	}
	f.run(exitRefused, "export", "-id", testutil.ID(1))
}

func TestCommandsEndIntegration(t *testing.T) {
	f := setup(t)
	one := f.google("one", 1)
	normal := workLimit
	workLimit = 2 * time.Second
	t.Cleanup(func() { workLimit = normal })
	hold, err := f.pool.Begin(f.ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = hold.Rollback(f.ctx) }()
	if _, err := hold.Exec(f.ctx, `SELECT 1 FROM users FOR UPDATE`); err != nil {
		t.Fatal(err)
	}
	started := time.Now()
	f.run(exitFailed, "erase", "-id", one)
	if waited := time.Since(started); waited > 20*time.Second {
		t.Error("the command waited", waited)
	}
}
