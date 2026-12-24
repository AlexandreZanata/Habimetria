package postgres

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5"
)

var ErrSessionLimit = errors.New("device session limit reached")

type Device struct {
	ID       string `json:"id"`
	Platform string `json:"platform"`
	Label    string `json:"label"`
}
type DeviceGrant struct {
	ID, User string
	Expires  time.Time
	Seconds  int
}
type DeviceSession struct {
	ID       string    `json:"session_id"`
	Platform string    `json:"platform"`
	Label    string    `json:"label"`
	Created  time.Time `json:"created_at"`
	LastUsed time.Time `json:"last_used_at"`
	Expires  time.Time `json:"expires_at"`
}

// accountHolder accepts a password or a Google identity: asking only for the
// password would refuse everybody who entered with Google.
const accountHolder = `u.panel_active AND u.panel_role='user' AND u.deleted_at IS NULL AND (u.panel_password IS NOT NULL
	OR EXISTS(SELECT 1 FROM account_google_identities g WHERE g.user_id=u.id))`

func deviceUser(ctx context.Context, tx pgx.Tx, user string) error {
	if _, err := tx.Exec(ctx, `LOCK TABLE users IN ROW EXCLUSIVE MODE`); err != nil {
		return fmt.Errorf("lock device identity table: %w", err)
	}
	var id string
	err := tx.QueryRow(ctx, `SELECT u.id::text FROM users u WHERE u.id=$1 AND `+accountHolder+` FOR UPDATE OF u`, user).Scan(&id)
	return panelMissing(err)
}

// revokeDevice says whether the session was still usable until now.
func revokeDevice(ctx context.Context, tx pgx.Tx, id, reason string) (bool, error) {
	var usable bool
	err := tx.QueryRow(ctx, `UPDATE account_device_sessions SET revoked_at=clock_timestamp(),revoke_reason=$2
		WHERE id=$1 AND revoked_at IS NULL RETURNING expires_at>clock_timestamp()`, id, reason).Scan(&usable)
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return false, fmt.Errorf("revoke device family: %w", err)
	}
	return usable, nil
}

// endDevice is every sign-out, of this phone or of another one. Repeating it
// ends nothing and leaves no second record.
func endDevice(ctx context.Context, tx pgx.Tx, user, id, address string) error {
	ended, err := revokeDevice(ctx, tx, id, "logout")
	if err != nil || !ended {
		return err
	}
	return recordAccess(ctx, tx, user, address, accessSignOut)
}

func deviceAccess(ctx context.Context, tx pgx.Tx, grant *DeviceGrant, access, refresh []byte) error {
	if _, err := tx.Exec(ctx, `DELETE FROM account_access_sessions WHERE family_id=$1`, grant.ID); err != nil {
		return fmt.Errorf("replace device access: %w", err)
	}
	if _, err := tx.Exec(ctx, `INSERT INTO account_refresh_tokens(token_hash,session_id) VALUES($1,$2)`, refresh, grant.ID); err != nil {
		return fmt.Errorf("issue device refresh: %w", err)
	}
	if err := tx.QueryRow(ctx, `INSERT INTO account_access_sessions(token_hash,user_id,family_id,created_at,expires_at)
		VALUES($1,$2,$3,statement_timestamp(),LEAST(statement_timestamp()+interval '15 minutes',$4))
		RETURNING floor(EXTRACT(EPOCH FROM(expires_at-created_at)))::int`, access, grant.User, grant.ID, grant.Expires).Scan(&grant.Seconds); err != nil {
		return fmt.Errorf("issue device access: %w", err)
	}
	return nil
}

func pruneDeviceFamilies(ctx context.Context, tx pgx.Tx) error {
	if _, err := tx.Exec(ctx, expiredDevices); err != nil {
		return fmt.Errorf("prune expired device families: %w", err)
	}
	return nil
}
