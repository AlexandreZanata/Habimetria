package postgres

import (
	"context"
	"fmt"

	"github.com/jackc/pgx/v5"
)

// ErrSessionEnded is a session that ended while its account still exists. For
// who does not need the difference it is an ErrNotFound like any other.
var ErrSessionEnded = fmt.Errorf("session ended: %w", ErrNotFound)

// Authority is the User of a request and the session that let it in. An
// operation that ends something uses the session itself, not the token: a
// renewal of the same phone replaces the token at any moment.
type Authority struct {
	PanelActor
	Family string // The device session; empty in an access without a device.
	Access []byte // Digest of the token.
}

// holds repeats, for a User that the caller locked, what let the request in:
// both the User and the session may have ended while it waited for the lock.
func (a Authority) holds(ctx context.Context, tx pgx.Tx) (bool, error) {
	var holds bool
	err := tx.QueryRow(ctx, `SELECT EXISTS(SELECT 1 FROM users u WHERE u.id=$1 AND `+accountHolder+`) AND CASE WHEN $2=''
		THEN EXISTS(SELECT 1 FROM account_access_sessions WHERE token_hash=$3 AND user_id=$1 AND expires_at>clock_timestamp())
		ELSE EXISTS(SELECT 1 FROM account_device_sessions WHERE id=NULLIF($2,'')::uuid AND user_id=$1
			AND revoked_at IS NULL AND expires_at>clock_timestamp()) END`, a.ID, a.Family, a.Access).Scan(&holds)
	if err != nil {
		return false, fmt.Errorf("recheck account authority: %w", err)
	}
	return holds, nil
}
