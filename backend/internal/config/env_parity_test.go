package config

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

// infra/.env.example must match FromEnv defaults so a host run with
// `cp infra/.env.example infra/.env` behaves like unset env.
// Compose may override service addresses via ${VAR:-container-default};
// this test pins the host-run contract only. The two addresses that differ
// inside compose stay commented, still with the value a host run gets.
func TestEnvExampleMatchesFromEnv(t *testing.T) {
	commented := map[string]bool{"DATABASE_URL": true, "S3_ENDPOINT": true}
	keys := []string{
		"APP_ENV", "PORT", "DATABASE_URL", "VERIFY_BASE_URL", "PANEL_ORIGIN", "LEGACY_API_MODE",
		"API_SURFACE", "TRUSTED_PROXY", "GOOGLE_SIGN_IN_CLIENT_ID",
		"STORAGE_BACKEND", "S3_ENDPOINT", "S3_REGION", "S3_BUCKET",
		"S3_ACCESS_KEY", "S3_SECRET_KEY", "S3_PATH_STYLE", "LOCAL_STORAGE_DIR",
		"HMAC_KEY",
	}
	for key := range commerceEnvironmentValues(CommerceConfig{}) {
		keys = append(keys, key)
	}
	for key := range mailEnvironmentValues(AccountMailConfig{}) {
		keys = append(keys, key)
	}
	saved := make(map[string]string, len(keys))
	for _, k := range keys {
		if v, ok := os.LookupEnv(k); ok {
			saved[k] = v
		}
		if err := os.Unsetenv(k); err != nil {
			t.Fatalf("unset %s: %v", k, err)
		}
	}
	t.Cleanup(func() {
		for _, k := range keys {
			if v, ok := saved[k]; ok {
				_ = os.Setenv(k, v)
			} else {
				_ = os.Unsetenv(k)
			}
		}
	})

	raw, err := os.ReadFile(filepath.Join("..", "..", "..", "infra", ".env.example"))
	if err != nil {
		t.Fatalf("read .env.example: %v", err)
	}
	file := map[string]string{}
	for _, line := range strings.Split(string(raw), "\n") {
		k, v, assigned := strings.Cut(strings.TrimSpace(line), "=")
		name, isComment := strings.CutPrefix(k, "#")
		if !assigned || isComment && !commented[name] {
			continue
		}
		if !isComment && commented[name] {
			t.Errorf(".env.example sets %s, which would reach compose with a host address", name)
		}
		file[strings.TrimSpace(name)] = strings.TrimSpace(v)
	}

	got := FromEnv()
	want := map[string]string{
		"APP_ENV": got.Environment, "PORT": got.Port, "DATABASE_URL": got.DatabaseURL,
		"VERIFY_BASE_URL": got.VerifyBaseURL, "STORAGE_BACKEND": got.StorageBackend,
		"PANEL_ORIGIN":    got.PanelOrigin,
		"LEGACY_API_MODE": got.LegacyAPIMode,
		"API_SURFACE":     got.APISurface, "TRUSTED_PROXY": got.TrustedProxy,
		"GOOGLE_SIGN_IN_CLIENT_ID": got.GoogleClientID,
		"S3_ENDPOINT":              got.S3Endpoint, "S3_REGION": got.S3Region,
		"S3_BUCKET": got.S3Bucket, "S3_ACCESS_KEY": got.S3AccessKey,
		"S3_SECRET_KEY":     got.S3SecretKey,
		"S3_PATH_STYLE":     map[bool]string{true: "true", false: "false"}[got.S3PathStyle],
		"LOCAL_STORAGE_DIR": got.LocalDir, "HMAC_KEY": got.HMACKey,
	}
	for key, value := range commerceEnvironmentValues(got.Commerce) {
		want[key] = value
	}
	for key, value := range mailEnvironmentValues(got.AccountMail) {
		want[key] = value
	}
	for _, k := range keys {
		fv, ok := file[k]
		if !ok {
			t.Errorf(".env.example missing key %s (FromEnv default %q)", k, want[k])
			continue
		}
		if fv != want[k] {
			t.Errorf(".env.example %s=%q, FromEnv default %q", k, fv, want[k])
		}
	}
}

func TestRetiredPaymentSettingsHaveNoEffect(t *testing.T) {
	before := FromEnv()
	for _, key := range []string{"PAYMENTS_MODE", "PAYMENTS_PROVIDER", "STRIPE_SECRET_KEY", "STRIPE_API_BASE", "ASAAS_API_KEY", "ASAAS_API_BASE", "SEAL_PRICE_CENTS", "SEAL_CURRENCY"} {
		t.Setenv(key, "retired-fixture")
	}
	if after := FromEnv(); after != before {
		t.Fatal("retired per-seal payment configuration changed application settings")
	}
}
