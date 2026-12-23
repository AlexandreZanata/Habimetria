package httpapi

import (
	"errors"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"

	"vault/internal/httpapi/routepolicy"
	"vault/internal/service"
)

func TestAccountSurfaceInventory(t *testing.T) {
	want := map[string]routepolicy.Class{
		"GET /healthz":                            routepolicy.PublicControl,
		"GET /readyz":                             routepolicy.PublicControl,
		"GET /api/v1/ping":                        routepolicy.PublicControl,
		"POST /api/v1/account/sessions/google":    routepolicy.PublicControl,
		"POST /api/v1/account/sessions/refresh":   routepolicy.PublicControl,
		"GET /api/v1/account/profile":             routepolicy.AccountControl,
		"GET /api/v1/account/sessions":            routepolicy.AccountControl,
		"DELETE /api/v1/account/sessions/{id}":    routepolicy.AccountControl,
		"DELETE /api/v1/account/sessions/current": routepolicy.AccountControl,
		"DELETE /api/v1/account":                  routepolicy.AccountControl,
	}
	router := NewAccountRouter(service.NewHealth(stubPinger{}), nil)
	for _, rule := range router.Rules() {
		if class, ok := want[rule.Pattern]; !ok || class != rule.Class {
			t.Errorf("unexpected route: %+v", rule)
		}
		delete(want, rule.Pattern)
	}
	if len(want) != 0 {
		t.Errorf("missing routes: %v", want)
	}
	// Every other route of the full surface has to be unknown here.
	for _, rule := range apiRoutePolicies {
		method, path, found := strings.Cut(rule.Pattern, " ")
		if !found {
			method, path = "GET", rule.Pattern
		}
		path = strings.NewReplacer("{id}", "fixture", "{code}", "fixture", "{token}", "fixture").Replace(path)
		out := httptest.NewRecorder()
		router.ServeHTTP(out, httptest.NewRequest(method, path, nil))
		bound := false
		for _, r := range router.Rules() {
			bound = bound || r.Pattern == rule.Pattern
		}
		if !bound && out.Code != http.StatusNotFound && out.Code != http.StatusMethodNotAllowed {
			t.Errorf("%s answers %d on the account surface", rule.Pattern, out.Code)
		}
	}
}

func TestHealthDoesNotNameTheDatabase(t *testing.T) {
	router := NewAccountRouter(service.NewHealth(stubPinger{errors.New("dial db.example.test user=vault")}), nil)
	for path, want := range map[string]string{"/readyz": `"not_ready"`, "/healthz": `"database":"unreachable"`} {
		out := httptest.NewRecorder()
		router.ServeHTTP(out, httptest.NewRequest("GET", path, nil))
		if !strings.Contains(out.Body.String(), want) || strings.Contains(out.Body.String(), "example.test") {
			t.Errorf("%s: %d %s", path, out.Code, out.Body)
		}
	}
}
