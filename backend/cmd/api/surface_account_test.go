package main

import (
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"vault/internal/config"
	"vault/internal/store/postgres"
	"vault/internal/testutil"
	"vault/migrations"
)

func TestSurfacesFromConfigurationIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	google := config.Config{Environment: "development", APISurface: config.SurfaceAccount,
		GoogleClientID: "123456789012-fixture0client0id.apps.googleusercontent.com",
		// Opening the storage of the full surface would fail here.
		StorageBackend: "s3", S3Endpoint: "http://127.0.0.1:1"}
	account, err := surface(ctx, google, pool)
	if err != nil {
		t.Fatal(err)
	}
	full, err := surface(ctx, config.Config{Environment: "development", APISurface: config.SurfaceFull, StorageBackend: "local", LocalDir: t.TempDir(), PanelOrigin: "http://localhost:8080"}, pool)
	if err != nil {
		t.Fatal(err)
	}
	// Not three segments: refused before anybody asks Google for its keys.
	body := `{"id_token":"synthetic","nonce":"AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8","device":{"id":"` + testutil.ID(1) + `","platform":"android","label":"x"}}`
	for _, check := range []struct {
		method, path  string
		account, full int
	}{
		{"GET", "/readyz", 200, 200},
		{"POST", "/api/v1/account/sessions/google", 401, 503}, // full without a client id
		{"DELETE", "/api/v1/account", 401, 401},
		{"GET", "/painel/entrar", 404, 200},
		{"POST", "/api/v1/account/sessions", 405, 401},
		{"POST", "/api/v1/properties", 404, 403},
	} {
		sent := body
		if strings.HasSuffix(check.path, "/sessions") {
			sent = `{"email":"nobody@example.test","password":"synthetic fixture password"}`
		}
		for name, side := range map[string]struct {
			got  *httptest.ResponseRecorder
			want int
		}{"account": {httptest.NewRecorder(), check.account}, "full": {httptest.NewRecorder(), check.full}} {
			r := httptest.NewRequest(check.method, "http://localhost:8080"+check.path, strings.NewReader(sent)).WithContext(ctx)
			r.Header.Set("Content-Type", "application/json")
			if name == "account" {
				account.ServeHTTP(side.got, r)
			} else {
				full.ServeHTTP(side.got, r)
			}
			if side.got.Code != side.want {
				t.Errorf("%s surface: %s %s answers %d, want %d", name, check.method, check.path, side.got.Code, side.want)
			}
		}
	}
	google.GoogleClientID = " "
	if _, err := surface(ctx, google, pool); err == nil {
		t.Error("the account surface started without a usable client id")
	}
}

// A database that holds the request must not hold it for longer than the app waits.
func TestAccountRequestsEndIntegration(t *testing.T) {
	ctx, pool := testutil.Database(t)
	if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
		t.Fatal(err)
	}
	normal := accountDeadline
	if normal >= 15*time.Second {
		t.Error("the app gives up before the server:", normal)
	}
	accountDeadline = 300 * time.Millisecond
	t.Cleanup(func() { accountDeadline = normal })
	account, err := surface(ctx, config.Config{Environment: "development", APISurface: config.SurfaceAccount,
		GoogleClientID: "123456789012-fixture0client0id.apps.googleusercontent.com"}, pool)
	if err != nil {
		t.Fatal(err)
	}
	hold, err := pool.Begin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = hold.Rollback(ctx) }()
	if _, err := hold.Exec(ctx, `LOCK TABLE panel_login_limits`); err != nil {
		t.Fatal(err)
	}
	answered := make(chan int, 1)
	go func() {
		out := httptest.NewRecorder()
		r := httptest.NewRequest("POST", "/api/v1/account/sessions/refresh", strings.NewReader(`{"refresh_token":"x","device_id":"x"}`)).WithContext(ctx)
		r.Header.Set("Content-Type", "application/json")
		account.ServeHTTP(out, r)
		answered <- out.Code
	}()
	select {
	case code := <-answered:
		if code != 503 {
			t.Error("a request without a database answered", code)
		}
	case <-time.After(10 * time.Second):
		t.Fatal("the request waits as long as the database does")
	}
	// The server also stops waiting, or the locks would pile up behind it.
	for range 100 {
		var waiting int
		if err := pool.QueryRow(ctx, `SELECT count(*) FROM pg_stat_activity WHERE datname=current_database() AND wait_event_type='Lock'`).Scan(&waiting); err != nil {
			t.Fatal(err)
		}
		if waiting == 0 {
			return
		}
		time.Sleep(50 * time.Millisecond)
	}
	t.Error("the abandoned statement still waits in the database")
}
