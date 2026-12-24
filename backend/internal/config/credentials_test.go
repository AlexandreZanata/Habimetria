package config

import (
	"strings"
	"testing"
)

func productionConfig() Config {
	return Config{
		Environment: "production", HMACKey: strings.Repeat("x", 32), StorageBackend: "s3",
		DatabaseURL: "postgres://app:synthetic-password@db.example.test:5432/app",
		S3AccessKey: "synthetic-access", S3SecretKey: "synthetic-secret",
	}
}

func TestProductionRejectsDevelopmentCredentials(t *testing.T) {
	if err := productionConfig().Validate(); err != nil {
		t.Fatalf("configured production rejected: %v", err)
	}
	cases := map[string]func(*Config){
		"database url":     func(c *Config) { c.DatabaseURL = "postgres://vault:vault@db.example.test:5432/vault" },
		"database dsn":     func(c *Config) { c.DatabaseURL = "host=db.example.test user=app password=vault" },
		"broken database":  func(c *Config) { c.DatabaseURL = "postgres://app:synthetic-password@db:bad/app" },
		"object store key": func(c *Config) { c.S3AccessKey = devS3AccessKey },
		"object secret":    func(c *Config) { c.S3SecretKey = devS3SecretKey },
	}
	for name, change := range cases {
		cfg := productionConfig()
		change(&cfg)
		err := cfg.Validate()
		if err == nil {
			t.Fatalf("production accepted unsafe setting: %s", name)
		}
		if strings.Contains(err.Error(), "synthetic-password") || strings.Contains(err.Error(), devS3SecretKey) {
			t.Fatalf("error repeats a credential: %s", name)
		}
	}
}

// The defaults of FromEnv are the development credentials: an operator who
// forgets a variable must get a refusal, not a running server.
func TestProductionRejectsUnsetCredentials(t *testing.T) {
	for _, key := range []string{"DATABASE_URL", "S3_ACCESS_KEY", "S3_SECRET_KEY", "STORAGE_BACKEND"} {
		t.Setenv(key, "")
	}
	t.Setenv("APP_ENV", "production")
	t.Setenv("HMAC_KEY", strings.Repeat("x", 32))
	if err := FromEnv().Validate(); err == nil || !strings.Contains(err.Error(), "DATABASE_URL") {
		t.Fatalf("production started with the default database: %v", err)
	}
	t.Setenv("DATABASE_URL", "postgres://app:synthetic-password@db.example.test:5432/app")
	if err := FromEnv().Validate(); err == nil || !strings.Contains(err.Error(), "S3_ACCESS_KEY") {
		t.Fatalf("production started with the default object store: %v", err)
	}
}

// Misspelling the variable APP_ENV leaves the development default behind. The
// public origin alone must keep the published credentials out.
func TestPublicOriginRejectsDevelopmentCredentials(t *testing.T) {
	for _, key := range []string{"APP_ENV", "DATABASE_URL", "S3_ACCESS_KEY", "S3_SECRET_KEY", "STORAGE_BACKEND", "PANEL_ORIGIN"} {
		t.Setenv(key, "")
	}
	t.Setenv("HMAC_KEY", strings.Repeat("x", 32))
	t.Setenv("VERIFY_BASE_URL", "https://api.example.test")
	if err := FromEnv().Validate(); err == nil || !strings.Contains(err.Error(), "DATABASE_URL") {
		t.Fatalf("public server started with the development database: %v", err)
	}
	t.Setenv("DATABASE_URL", "postgres://app:synthetic-password@db.example.test:5432/app")
	if err := FromEnv().Validate(); err == nil || !strings.Contains(err.Error(), "S3_ACCESS_KEY") {
		t.Fatalf("public server started with the development object store: %v", err)
	}
	t.Setenv("S3_ACCESS_KEY", "synthetic-access")
	t.Setenv("S3_SECRET_KEY", "synthetic-secret")
	if err := FromEnv().Validate(); err != nil {
		t.Fatalf("configured public server rejected: %v", err)
	}
}

func TestCredentialRulesStayOutOfOtherModes(t *testing.T) {
	local := productionConfig()
	local.StorageBackend, local.S3AccessKey, local.S3SecretKey = "local", devS3AccessKey, devS3SecretKey
	if err := local.Validate(); err != nil {
		t.Fatalf("unused object store settings blocked local storage: %v", err)
	}
	development := productionConfig()
	development.Environment = "development"
	development.DatabaseURL = "postgres://vault:vault@localhost:5432/vault"
	development.S3AccessKey, development.S3SecretKey = devS3AccessKey, devS3SecretKey
	if err := development.Validate(); err != nil {
		t.Fatalf("development defaults rejected: %v", err)
	}
}
