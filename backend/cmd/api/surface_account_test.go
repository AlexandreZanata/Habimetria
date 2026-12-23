package main

import (
	"net/http/httptest"
	"strings"
	"testing"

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
