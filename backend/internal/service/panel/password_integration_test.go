package panel_test

import (
	"bytes"
	"crypto/sha256"
	"testing"

	"vault/internal/service/panel"
	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"
)

// Whoever reads the table must not find the address by trying all of them.
func TestCountersDoNotRevealTheSourceIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	service := panel.New(postgres.NewPanelStore(pool))
	for range 2 {
		if err := service.AllowAuthentication(ctx, "203.0.113.200", ""); err != nil {
			t.Fatal(err)
		}
	}
	var key []byte
	var attempts int
	if err := pool.QueryRow(ctx, `SELECT key_hash,attempts FROM panel_login_limits`).Scan(&key, &attempts); err != nil || attempts != 2 {
		t.Fatal("one source is not one counter", attempts, err)
	}
	if digest := sha256.Sum256([]byte("ip:203.0.113.200")); bytes.Equal(key, digest[:]) {
		t.Error("the counter is a digest anybody can compute")
	}
}
