package postgres

import (
	"context"
	"errors"
	"fmt"

	"github.com/jackc/pgx/v5"
)

func (s *AccountStore) RotateDevice(ctx context.Context, digest []byte, device string, access, next []byte, address string) (DeviceGrant, error) {
	var grant DeviceGrant
	err := s.pool.QueryRow(ctx, `SELECT f.id::text,f.user_id::text FROM account_refresh_tokens r
		JOIN account_device_sessions f ON f.id=r.session_id WHERE r.token_hash=$1`, digest).Scan(&grant.ID, &grant.User)
	if err != nil {
		return grant, panelMissing(err)
	}
	var denied error
	err = pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		if err := deviceUser(ctx, tx, grant.User); errors.Is(err, ErrNotFound) {
			return endedDevice(ctx, tx, grant.ID)
		} else if err != nil {
			return err
		}
		var actual string
		var live, unexpired bool
		var generation int
		if err := tx.QueryRow(ctx, `SELECT device_id::text,revoked_at IS NULL,expires_at>clock_timestamp(),generation,expires_at
			FROM account_device_sessions WHERE id=$1 AND user_id=$2 FOR UPDATE`, grant.ID, grant.User).
			Scan(&actual, &live, &unexpired, &generation, &grant.Expires); err != nil {
			return panelMissing(err)
		}
		if actual != device {
			denied = ErrNotFound
			return nil
		}
		if !live {
			denied = ErrSessionEnded
			return nil
		}
		var used bool
		if err := tx.QueryRow(ctx, `SELECT used_at IS NOT NULL FROM account_refresh_tokens
			WHERE token_hash=$1 AND session_id=$2 FOR UPDATE`, digest, grant.ID).Scan(&used); err != nil {
			return panelMissing(err)
		}
		reason := ""
		switch {
		case !unexpired:
			reason = "expired"
		case used:
			reason = "refresh_reuse"
		case generation >= 8192:
			reason = "rotation_limit"
		}
		if reason != "" {
			denied = ErrSessionEnded
			_, err := revokeDevice(ctx, tx, grant.ID, reason)
			return err
		}
		if _, err := tx.Exec(ctx, `UPDATE account_refresh_tokens SET used_at=clock_timestamp() WHERE token_hash=$1`, digest); err != nil {
			return fmt.Errorf("consume device refresh: %w", err)
		}
		if _, err := tx.Exec(ctx, `UPDATE account_device_sessions SET generation=generation+1,last_used_at=clock_timestamp() WHERE id=$1`, grant.ID); err != nil {
			return fmt.Errorf("record device rotation: %w", err)
		}
		if err := deviceAccess(ctx, tx, &grant, access, next); err != nil {
			return err
		}
		if err := googleSeen(ctx, tx, grant.User); err != nil {
			return err
		}
		if err := recordAccess(ctx, tx, grant.User, address, accessRenewal); err != nil {
			return err
		}
		return pruneDeviceFamilies(ctx, tx)
	})
	// A reused proof must commit revocation, never roll it back with the denial.
	if err == nil {
		err = denied
	}
	return grant, err
}

// endedDevice answers for a User that cannot hold a session. A deletion takes
// the sessions with it, so one that is still here belongs to an account that
// still exists, for example suspended.
func endedDevice(ctx context.Context, tx pgx.Tx, id string) error {
	var kept bool
	if err := tx.QueryRow(ctx, `SELECT EXISTS(SELECT 1 FROM account_device_sessions WHERE id=$1)`, id).Scan(&kept); err != nil {
		return fmt.Errorf("look for ended device session: %w", err)
	}
	if kept {
		return ErrSessionEnded
	}
	return ErrNotFound
}
