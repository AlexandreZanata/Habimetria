package main

import (
	"context"
	"log"
	"net"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"vault/internal/config"
	"vault/internal/httpapi"
	"vault/internal/store/postgres"
	"vault/migrations"

	"github.com/jackc/pgx/v5/pgxpool"
)

func main() {
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	cfg := config.FromEnv()

	if err := cfg.Validate(); err != nil {
		log.Fatalf("invalid config: %v", err)
	}

	dbCtx, cancel := context.WithTimeout(ctx, 10*time.Second)
	defer cancel()

	pool, err := postgres.Open(dbCtx, cfg.DatabaseURL)
	if err != nil {
		log.Fatalf("open postgres: %v", err)
	}
	defer pool.Close()

	if err := postgres.Apply(dbCtx, pool, migrations.FS); err != nil {
		log.Fatalf("apply migrations: %v", err)
	}

	routes, err := surface(dbCtx, cfg, pool)
	if err != nil {
		log.Fatalf("configure %s surface: %v", cfg.APISurface, err)
	}

	listener, err := net.Listen("tcp", ":"+cfg.Port)
	if err != nil {
		log.Fatalf("listen: %v", err)
	}
	log.Printf("vault api listening on :%s with the %s surface", cfg.Port, cfg.APISurface)
	if err := serve(ctx, newServer(httpapi.SecurityHeaders(routes)), listener, shutdownTimeout); err != nil {
		log.Fatalf("api stopped: %v", err)
	}
}

func surface(ctx context.Context, cfg config.Config, pool *pgxpool.Pool) (http.Handler, error) {
	if cfg.APISurface == config.SurfaceAccount {
		return accountSurface(cfg, pool)
	}
	return fullSurface(ctx, cfg, pool)
}
