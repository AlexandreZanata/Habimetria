package panelweb_test

import (
	"strings"
	"testing"

	"vault/internal/service/account"
	"vault/internal/store/postgres"
)

func TestStaffSeeAGoogleUserAsWhatItIsIntegration(t *testing.T) {
	h := integration(t)
	owner, _ := h.primary()
	for _, name := range []string{"stays", "leaves"} {
		_, err := h.pool.Exec(h.ctx, `WITH u AS (INSERT INTO users(email,display_name) VALUES($1||'@example.test',$1) RETURNING id),
			g AS (INSERT INTO account_google_identities(google_sub,user_id) SELECT $1,id FROM u)
			INSERT INTO panel_audit(actor_id,event) SELECT id,'signed_in' FROM u`, name)
		require(t, err)
	}
	require(t, account.NewDeletion(postgres.NewAccountStore(h.pool)).ByOperator(h.ctx, h.accountID("leaves@example.test")))

	page := h.call("GET", "/painel/usuarios", owner, nil, 200).Body.String()
	_, row, found := strings.Cut(page, "stays@example.test")
	row, _, _ = strings.Cut(row, "</details>")
	if !found || !strings.Contains(row, "Conta do Google") || !strings.Contains(row, ">Ativo<") || strings.Contains(row, "legada") {
		t.Errorf("wrong label for a Google User: %s", row)
	}
	if strings.Contains(page, "deleted.invalid") || strings.Contains(page, "leaves") {
		t.Error("staff see a deleted User")
	}
	activity := h.call("GET", "/painel/atividade", owner, nil, 200).Body.String()
	if !strings.Contains(activity, "<td>Conta excluída</td>") || strings.Contains(activity, "leaves") {
		t.Error("the history does not say that the actor was deleted")
	}
}
