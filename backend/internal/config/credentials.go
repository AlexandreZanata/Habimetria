package config

import (
	"errors"

	"github.com/jackc/pgx/v5/pgconn"
)

// Credentials published in this repository for local development. Anyone can
// read them, so only a server on local HTTP starts with any of them.
const (
	devDatabasePassword = "vault"
	devS3AccessKey      = "minio"
	devS3SecretKey      = "minio12345"
)

// validateCredentials runs in production and for every advertised origin that
// is not local HTTP. Messages name the setting and never repeat its value.
func (c Config) validateCredentials() error {
	database, err := pgconn.ParseConfig(c.DatabaseURL)
	if err != nil {
		return errors.New("DATABASE_URL must be a valid PostgreSQL connection string")
	}
	if database.Password == devDatabasePassword {
		return errors.New("DATABASE_URL must not use the development password outside local HTTP development")
	}
	if c.StorageBackend == "local" || c.APISurface == SurfaceAccount {
		return nil
	}
	if c.S3AccessKey == devS3AccessKey || c.S3SecretKey == devS3SecretKey {
		return errors.New("S3_ACCESS_KEY and S3_SECRET_KEY must not use the development values outside local HTTP development")
	}
	return nil
}
