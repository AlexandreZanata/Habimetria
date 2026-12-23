package config

import (
	"net/netip"
	"slices"
	"strings"
	"testing"
)

const testClientID = "123456789012-fixture0client0id.apps.googleusercontent.com"

func accountOnly() Config {
	return Config{Environment: "production", APISurface: SurfaceAccount, GoogleClientID: testClientID, HMACKey: devHMAC,
		DatabaseURL: "postgres://account:synthetic-fixture-value@database.example.test/vault", StorageBackend: "s3",
		S3AccessKey: devS3AccessKey, S3SecretKey: devS3SecretKey,
		AccountMail: AccountMailConfig{Enabled: "false", Mode: "starttls"}}
}

func TestAccountSurfaceNeedsOnlyTheAccount(t *testing.T) {
	// It signs and stores nothing, so the signing and storage keys do not matter.
	if err := accountOnly().Validate(); err != nil {
		t.Fatalf("account surface refused: %v", err)
	}
	full := accountOnly()
	full.APISurface = SurfaceFull
	if err := full.Validate(); err == nil {
		t.Fatal("the full surface lost its protections")
	}
}

func TestAccountSurfaceRefusals(t *testing.T) {
	for name, change := range map[string]func(*Config){
		"unknown surface":      func(c *Config) { c.APISurface = "acount" },
		"no client id":         func(c *Config) { c.GoogleClientID = "" },
		"not a client id":      func(c *Config) { c.GoogleClientID = "GOCSPX-synthetic" },
		"space in client id":   func(c *Config) { c.GoogleClientID = " " + testClientID },
		"panel":                func(c *Config) { c.PanelOrigin = "https://panel.example.test" },
		"mail":                 func(c *Config) { c.AccountMail.Enabled = "true" },
		"mail origin":          func(c *Config) { c.AccountMail.Origin = "https://panel.example.test" },
		"mail password":        func(c *Config) { c.AccountMail.PasswordFile = "/run/secrets/smtp" },
		"development password": func(c *Config) { c.DatabaseURL = "postgres://vault:vault@localhost/vault" },
		"forgotten environment": func(c *Config) {
			c.Environment, c.DatabaseURL = "development", "postgres://vault:vault@database.example.test/vault"
		},
	} {
		cfg := accountOnly()
		change(&cfg)
		if err := cfg.Validate(); err == nil {
			t.Errorf("%s accepted", name)
		} else if strings.Contains(err.Error(), "synthetic") {
			t.Errorf("%s: the refusal repeats a value", name)
		}
	}
	local := accountOnly()
	local.Environment, local.DatabaseURL = "development", "postgres://vault:vault@localhost/vault"
	if err := local.Validate(); err != nil {
		t.Fatalf("local development of the account surface refused: %v", err)
	}
}

func TestTrustedProxies(t *testing.T) {
	want := []netip.Prefix{netip.MustParsePrefix("127.0.0.1/32"), netip.MustParsePrefix("172.18.0.0/16"), netip.MustParsePrefix("fd00::/8")}
	got, err := Config{TrustedProxy: "127.0.0.1/32, 172.18.0.1/16,fd00::/8"}.TrustedProxies()
	if err != nil || !slices.Equal(got, want) {
		t.Fatal(got, err)
	}
	if got, err = (Config{}).TrustedProxies(); err != nil || len(got) != 0 {
		t.Fatal("a proxy is trusted without a setting", got, err)
	}
	for _, bad := range []string{"127.0.0.1", "0.0.0.0/0", "::/0", "127.0.0.1/32,", "proxy.example.test", "127.0.0.1/33"} {
		if err := (Config{TrustedProxy: bad}).Validate(); err == nil {
			t.Errorf("TRUSTED_PROXY=%q accepted", bad)
		}
	}
}

func TestSurfaceFromEnvironment(t *testing.T) {
	for _, key := range []string{"API_SURFACE", "TRUSTED_PROXY", "GOOGLE_SIGN_IN_CLIENT_ID"} {
		t.Setenv(key, "")
	}
	if c := FromEnv(); c.APISurface != SurfaceFull || c.TrustedProxy != "" || c.GoogleClientID != "" {
		t.Fatal("wrong defaults")
	}
	t.Setenv("API_SURFACE", "account")
	t.Setenv("TRUSTED_PROXY", "127.0.0.1/32")
	t.Setenv("GOOGLE_SIGN_IN_CLIENT_ID", testClientID)
	if c := FromEnv(); c.APISurface != SurfaceAccount || c.TrustedProxy != "127.0.0.1/32" || c.GoogleClientID != testClientID {
		t.Fatal("settings not read")
	}
}
