package httpapi

import (
	"errors"
	"net/http"

	"vault/internal/store/postgres"
)

func (h *AccountHandler) Delete(w http.ResponseWriter, r *http.Request) {
	if h.Deletion == nil {
		accountError(w, 503, "verification_unavailable")
		return
	}
	err := h.Deletion.ByHolder(r.Context(), accountActor(r), h.Sources.Address(r))
	if errors.Is(err, postgres.ErrHostedData) {
		accountError(w, 409, "hosted_data")
		return
	}
	if err != nil {
		h.deviceError(w, r, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
