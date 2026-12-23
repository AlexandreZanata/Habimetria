package httpapi

import (
	"net/http"

	"vault/internal/httpapi/routepolicy"
	"vault/internal/service"
)

// NewAccountRouter binds the surface that serves only the optional account.
// Whatever is not bound here does not exist there, whoever asks for it.
func NewAccountRouter(health *service.HealthService, account *AccountHandler) *routepolicy.Router {
	mux := routepolicy.New(apiRoutePolicies, func(rule routepolicy.Rule, next http.Handler) http.Handler {
		if rule.Class == routepolicy.AccountControl {
			return account.Guard(next)
		}
		return nil
	})
	bindAccount(mux, health, account)
	return mux
}

// bindAccount holds the routes common to both surfaces.
func bindAccount(mux *routepolicy.Router, health *service.HealthService, account *AccountHandler) {
	hh := NewHealthHandler(health)
	mux.HandleFunc("GET /healthz", hh.Live)
	mux.HandleFunc("GET /readyz", hh.Ready)
	mux.HandleFunc("GET /api/v1/ping", func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, map[string]string{"ping": "pong"})
	})
	mux.HandleFunc("POST /api/v1/account/sessions/google", account.EnterWithGoogle)
	mux.HandleFunc("POST /api/v1/account/sessions/refresh", account.Refresh)
	mux.HandleFunc("GET /api/v1/account/profile", account.Profile)
	mux.HandleFunc("GET /api/v1/account/sessions", account.Devices)
	mux.HandleFunc("DELETE /api/v1/account/sessions/{id}", account.RevokeDevice)
	mux.HandleFunc("DELETE /api/v1/account/sessions/current", account.Logout)
	mux.HandleFunc("DELETE /api/v1/account", account.Delete)
}
