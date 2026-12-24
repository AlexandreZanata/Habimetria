package httpapi

import (
	"net/http"

	"vault/internal/service"
)

// HealthHandler serves GET /healthz (always 200), GET /readyz and
// GET /api/v1/ping (200/503).
type HealthHandler struct {
	health *service.HealthService
}

// NewHealthHandler wires the health service. No DB access here.
func NewHealthHandler(h *service.HealthService) *HealthHandler {
	return &HealthHandler{health: h}
}

func (h *HealthHandler) Live(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, h.health.Check(r.Context()))
}

// Ping is the question of the app before it spends a renewal secret, which works
// once: without the database the answer has to be no.
func (h *HealthHandler) Ping(w http.ResponseWriter, r *http.Request) {
	if !h.health.Ready(r.Context()) {
		writeJSON(w, http.StatusServiceUnavailable, map[string]string{"ping": "unavailable"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"ping": "pong"})
}

func (h *HealthHandler) Ready(w http.ResponseWriter, r *http.Request) {
	if !h.health.Ready(r.Context()) {
		writeJSON(w, http.StatusServiceUnavailable, map[string]string{"status": "not_ready"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"status": "ready"})
}
