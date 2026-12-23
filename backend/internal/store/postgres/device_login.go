package postgres

import (
	"bytes"
	"context"
	"fmt"

	"github.com/jackc/pgx/v5"
)

const liveDevices = 20

func (s *AccountStore) StartDevice(ctx context.Context, user, id string, password, access, refresh []byte, device Device, address string) (DeviceGrant, error) {
	grant := DeviceGrant{ID: id, User: user}
	// A User without a password has none stored either, and nothing equals nothing.
	if len(password) == 0 {
		return grant, ErrNotFound
	}
	err := pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		if err := deviceUser(ctx, tx, user); err != nil {
			return err
		}
		var current []byte
		if err := tx.QueryRow(ctx, `SELECT panel_password FROM users WHERE id=$1`, user).Scan(&current); err != nil {
			return fmt.Errorf("recheck device credential: %w", err)
		}
		if !bytes.Equal(current, password) {
			return ErrNotFound
		}
		return openDevice(ctx, tx, &grant, access, refresh, device, address, false)
	})
	return grant, err
}

// openDevice opens the session of a User that the caller locked and checked.
// Over the limit it refuses, or ends the oldest sessions when asked to make room.
func openDevice(ctx context.Context, tx pgx.Tx, grant *DeviceGrant, access, refresh []byte, device Device, address string, makeRoom bool) error {
	if err := pruneDeviceFamilies(ctx, tx); err != nil {
		return err
	}
	if _, err := tx.Exec(ctx, `UPDATE account_device_sessions SET revoked_at=clock_timestamp(),revoke_reason='replaced'
		WHERE user_id=$1 AND device_id=$2 AND revoked_at IS NULL`, grant.User, device.ID); err != nil {
		return fmt.Errorf("replace installation session: %w", err)
	}
	if makeRoom {
		if _, err := tx.Exec(ctx, `UPDATE account_device_sessions SET revoked_at=clock_timestamp(),revoke_reason='replaced'
			WHERE id IN (SELECT id FROM account_device_sessions WHERE user_id=$1 AND revoked_at IS NULL
			AND expires_at>clock_timestamp() ORDER BY created_at DESC,id DESC OFFSET $2)`, grant.User, liveDevices-1); err != nil {
			return fmt.Errorf("end oldest device session: %w", err)
		}
	}
	var count int
	if err := tx.QueryRow(ctx, `SELECT count(*) FROM account_device_sessions WHERE user_id=$1 AND revoked_at IS NULL
		AND expires_at>clock_timestamp()`, grant.User).Scan(&count); err != nil {
		return fmt.Errorf("count device sessions: %w", err)
	}
	if count >= liveDevices {
		return ErrSessionLimit
	}
	if err := tx.QueryRow(ctx, `INSERT INTO account_device_sessions(id,user_id,device_id,platform,label)
		VALUES($1,$2,$3,$4,$5) RETURNING expires_at`, grant.ID, grant.User, device.ID, device.Platform, device.Label).Scan(&grant.Expires); err != nil {
		return fmt.Errorf("create device family: %w", err)
	}
	if err := deviceAccess(ctx, tx, grant, access, refresh); err != nil {
		return err
	}
	if err := recordAccess(ctx, tx, grant.User, address, accessEntry); err != nil {
		return err
	}
	return panelAudit(ctx, tx, grant.User, "signed_in", nil)
}
