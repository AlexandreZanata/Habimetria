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
	a := r.Context().Value(accountActorKey{}).(postgres.PanelActor)
	err := h.Deletion.ByHolder(r.Context(), a.ID, h.Sources.Address(r))
	if errors.Is(err, postgres.ErrHostedData) {
		accountError(w, 409, "hosted_data")
		return
	}
	if err != nil {
		deviceError(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
