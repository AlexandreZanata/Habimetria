package main

import (
	"fmt"
	"log"
	"net/http"
	"time"

	"vault/internal/config"
	"vault/internal/googleidentity"
	"vault/internal/httpapi"
	"vault/internal/httpapi/accountauth"
	"vault/internal/service"
	"vault/internal/service/account"
	"vault/internal/service/panel"
	"vault/internal/store/postgres"

	"github.com/jackc/pgx/v5/pgxpool"
)

// accountSurface serves only the optional account. It opens no storage, panel or
// mail; the panel service is here only for its limit of attempts.
func accountSurface(cfg config.Config, pool *pgxpool.Pool) (http.Handler, error) {
	credentials := panel.New(postgres.NewPanelStore(pool))
	h := &httpapi.AccountHandler{
		Authentication: account.NewAuthentication(postgres.NewAccountStore(pool), credentials), Credentials: credentials,
	}
	if err := offerGoogle(h, cfg, pool); err != nil {
		return nil, err
	}
	if cfg.TrustedProxy == "" {
		log.Print("TRUSTED_PROXY is empty: behind a proxy, everybody counts as one source")
	}
	return withDeadline(httpapi.NewAccountRouter(service.NewHealth(pool), h), accountDeadline), nil
}

// offerGoogle adds what both surfaces share: the deletion, the source behind a
// known proxy and, with a client id, the entry with Google.
func offerGoogle(h *httpapi.AccountHandler, cfg config.Config, pool *pgxpool.Pool) error {
	proxies, err := cfg.TrustedProxies()
	if err != nil {
		return err
	}
	store := postgres.NewAccountStore(pool)
	h.Sources, h.Deletion = accountauth.NewSources(proxies), account.NewDeletion(store)
	if cfg.GoogleClientID == "" {
		return nil
	}
	verifier, err := googleidentity.New(cfg.GoogleClientID, &http.Client{Timeout: 5 * time.Second}, time.Now)
	if err != nil {
		return fmt.Errorf("configure google sign-in: %w", err)
	}
	h.Google, err = account.NewGoogleEntry(store, verifier)
	return err
}
