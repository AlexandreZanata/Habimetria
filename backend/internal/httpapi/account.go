package httpapi

import (
	"context"
	"errors"
	"net/http"

	"vault/internal/credential"
	"vault/internal/httpapi/accountauth"
	"vault/internal/service/account"
	"vault/internal/service/panel"
	"vault/internal/store/postgres"
)

type AccountHandler struct {
	Registration   *account.Registration
	Verification   *account.Verification
	Authentication *account.Authentication
	Credentials    *panel.Service
	Recovery       *account.RecoveryRequest
	PasswordReset  *account.PasswordReset
	Google         *account.GoogleEntry
	Deletion       *account.Deletion
	Sources        accountauth.Sources // the zero value trusts only the connection peer
	failures       failureLog
}

type accountActorKey struct{}

func (h *AccountHandler) Guard(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Cache-Control", "no-store")
		if h == nil || h.Authentication == nil {
			accountError(w, 503, "verification_unavailable")
			return
		}
		token, ok := accountauth.Bearer(r)
		if !ok {
			accountError(w, 401, "authentication_required")
			return
		}
		actor, err := h.Authentication.Session(r.Context(), token)
		if errors.Is(err, postgres.ErrNotFound) {
			accountError(w, 401, "authentication_required")
			return
		}
		if err != nil {
			h.unavailable(w, r, err, "verification_unavailable")
			return
		}
		next.ServeHTTP(w, r.WithContext(context.WithValue(r.Context(), accountActorKey{}, actor)))
	})
}

// accountActor is who Guard let in, with the session that did it.
func accountActor(r *http.Request) postgres.Authority {
	return r.Context().Value(accountActorKey{}).(postgres.Authority)
}

func (h *AccountHandler) Profile(w http.ResponseWriter, r *http.Request) {
	a := accountActor(r)
	writeJSON(w, 200, map[string]string{"id": a.ID, "email": a.Email, "name": a.Name})
}

func (h *AccountHandler) Logout(w http.ResponseWriter, r *http.Request) {
	if err := h.Authentication.Logout(r.Context(), accountActor(r), h.Sources.Address(r)); err != nil {
		h.unavailable(w, r, err, "verification_unavailable")
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *AccountHandler) Register(w http.ResponseWriter, r *http.Request) {
	if h == nil || h.Registration == nil {
		accountError(w, 503, "verification_unavailable")
		return
	}
	var input struct {
		Email string `json:"email"`
	}
	if !accountInput(w, r, &input) {
		return
	}
	err := h.Registration.Register(r.Context(), input.Email, h.Sources.Of(r))
	if errors.Is(err, account.ErrInput) {
		accountError(w, 400, "invalid_request")
		return
	}
	if err != nil {
		h.unavailable(w, r, err, "verification_unavailable")
		return
	}
	writeJSON(w, 202, map[string]string{"status": "verification_requested"})
}

func (h *AccountHandler) Verify(w http.ResponseWriter, r *http.Request) {
	if h == nil || h.Verification == nil || h.Credentials == nil {
		accountError(w, 503, "verification_unavailable")
		return
	}
	var input struct {
		Token    string `json:"token"`
		Password string `json:"password"`
	}
	if !accountInput(w, r, &input) || !h.limit(w, r, "") {
		return
	}
	err := h.Verification.Verify(r.Context(), input.Token, input.Password)
	if errors.Is(err, credential.ErrPolicy) {
		accountError(w, 400, "password_policy")
		return
	}
	if errors.Is(err, postgres.ErrNotFound) {
		accountError(w, 401, "invalid_verification")
		return
	}
	if err != nil {
		h.unavailable(w, r, err, "verification_unavailable")
		return
	}
	writeJSON(w, 200, map[string]string{"status": "email_verified"})
}

func (h *AccountHandler) Login(w http.ResponseWriter, r *http.Request) {
	if h == nil || h.Authentication == nil || h.Credentials == nil {
		accountError(w, 503, "verification_unavailable")
		return
	}
	var input struct {
		Email    string          `json:"email"`
		Password string          `json:"password"`
		Device   *account.Device `json:"device"`
	}
	if !accountInput(w, r, &input) || !h.limit(w, r, input.Email) {
		return
	}
	if input.Device != nil {
		pair, err := h.Authentication.LoginDevice(r.Context(), input.Email, input.Password, *input.Device, h.Sources.Address(r))
		if err != nil {
			h.deviceError(w, r, err)
			return
		}
		writeJSON(w, 200, pair)
		return
	}
	token, err := h.Authentication.Login(r.Context(), input.Email, input.Password, h.Sources.Address(r))
	if errors.Is(err, postgres.ErrNotFound) {
		accountError(w, 401, "authentication_required")
		return
	}
	if err != nil {
		h.unavailable(w, r, err, "verification_unavailable")
		return
	}
	writeJSON(w, 200, map[string]any{"access_token": token, "token_type": "Bearer", "expires_in": account.AccessSeconds})
}
