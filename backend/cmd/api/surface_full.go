package main

import (
	"context"
	"errors"
	"fmt"
	"net/http"

	"vault/internal/config"
	"vault/internal/httpapi"
	"vault/internal/httpapi/panelweb"
	"vault/internal/service"
	"vault/internal/service/panel"
	"vault/internal/storage"
	"vault/internal/storage/localstore"
	"vault/internal/storage/s3store"
	"vault/internal/store/postgres"

	"github.com/jackc/pgx/v5/pgxpool"
)

// fullSurface serves the hosted collection, the panel and every account route.
func fullSurface(ctx context.Context, cfg config.Config, pool *pgxpool.Pool) (http.Handler, error) {
	store, err := openStorage(ctx, cfg)
	if err != nil {
		return nil, fmt.Errorf("open storage: %w", err)
	}

	webService := panel.New(postgres.NewPanelStore(pool))
	accounts := connectedAccount(cfg, pool, webService)
	if err := offerGoogle(accounts, cfg, pool); err != nil {
		return nil, err
	}
	var webHandler http.Handler
	if cfg.PanelOrigin != "" {
		reader, ok := store.(storage.Reader)
		if !ok {
			return nil, errors.New("object storage does not support authenticated reads")
		}
		web, err := panelweb.NewConnected(webService, reader, cfg.PanelOrigin, panelweb.AccountServices{
			Registration: accounts.Registration, Verification: accounts.Verification, Recovery: accounts.Recovery, PasswordReset: accounts.PasswordReset})
		if err != nil {
			return nil, fmt.Errorf("configure panel: %w", err)
		}
		webHandler = web.Routes()
	}

	return httpapi.NewRouter(httpapi.Deps{
		Health:     service.NewHealth(pool),
		Property:   service.NewProperty(pool),
		Tenancy:    service.NewTenancy(pool),
		Inspection: service.NewInspection(pool),
		Room:       service.NewRoom(pool),
		Evidence:   service.NewEvidence(pool, store),
		Finding:    service.NewFinding(pool),
		Coverage:   service.NewCoverage(pool),
		Seal:       service.NewSeal(pool, cfg.HMACKey),
		Report:     service.NewReport(pool, store, cfg.VerifyBaseURL),
		Share:      service.NewShare(pool, store, cfg.VerifyBaseURL, cfg.HMACKey),
		Occurrence: service.NewOccurrence(pool),
		Compare:    service.NewCompare(pool),
		HMACKey:    cfg.HMACKey,
		Panel:      webHandler,
		Account:    accounts,
		Guard: panelweb.ProtectLegacy(webService, cfg.PanelOrigin, panelweb.LegacyPolicy{
			AllowUnclaimedDevelopment: cfg.LegacyAPIMode == config.LegacyUnclaimedDevelopment,
			API:                       accounts.Authentication,
		}),
	}), nil
}

// openStorage selects the S3 or local backend from env.
func openStorage(ctx context.Context, cfg config.Config) (storage.Port, error) {
	if cfg.StorageBackend == "local" {
		return localstore.New(cfg.LocalDir), nil
	}
	s := s3store.New(s3store.Config{
		Endpoint:     cfg.S3Endpoint,
		Region:       cfg.S3Region,
		Bucket:       cfg.S3Bucket,
		AccessKey:    cfg.S3AccessKey,
		SecretKey:    cfg.S3SecretKey,
		UsePathStyle: cfg.S3PathStyle,
	})
	if err := s.EnsureBucket(ctx); err != nil {
		return nil, fmt.Errorf("ensure bucket: %w", err)
	}
	return s, nil
}
