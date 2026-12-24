package httpapi

import (
	"errors"
	"net/http"

	"vault/internal/googleidentity"
	"vault/internal/service/account"
	"vault/internal/store/postgres"
)

func (h *AccountHandler) EnterWithGoogle(w http.ResponseWriter, r *http.Request) {
	if h == nil || h.Google == nil || h.Credentials == nil {
		accountError(w, 503, "verification_unavailable")
		return
	}
	var input struct {
		Token  string          `json:"id_token"`
		Nonce  string          `json:"nonce"`
		Device *account.Device `json:"device"`
	}
	if !accountInput(w, r, &input) || !h.limit(w, r, "") {
		return
	}
	if input.Device == nil {
		accountError(w, 400, "invalid_request")
		return
	}
	pair, err := h.Google.Enter(r.Context(), input.Token, input.Nonce, *input.Device, h.Sources.Address(r))
	if errors.Is(err, postgres.ErrEmailInUse) {
		accountError(w, 409, "email_in_use")
		return
	}
	if errors.Is(err, googleidentity.ErrRejected) {
		h.failures.note(r, err) // A wrong client id refuses everybody.
	}
	if err != nil {
		h.deviceError(w, r, err)
		return
	}
	writeJSON(w, 200, pair)
}
