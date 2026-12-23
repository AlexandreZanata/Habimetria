package postgres

import (
	"context"
	"errors"
	"fmt"

	"github.com/jackc/pgx/v5"
)

func (s *AccountStore) StartAccess(ctx context.Context, user string, password, digest []byte, address string) error {
	return pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		var id string
		err := tx.QueryRow(ctx, `SELECT id::text FROM users WHERE id=$1 AND panel_active
			AND panel_role='user' AND panel_password=$2 FOR UPDATE`, user, password).Scan(&id)
		if err != nil {
			return panelMissing(err)
		}
		if _, err := tx.Exec(ctx, `DELETE FROM account_access_sessions WHERE token_hash IN (
			SELECT token_hash FROM account_access_sessions WHERE expires_at<=clock_timestamp() LIMIT 100)`); err != nil {
			return fmt.Errorf("expire API access: %w", err)
		}
		if _, err := tx.Exec(ctx, `INSERT INTO account_access_sessions(token_hash,user_id,created_at,expires_at)
			VALUES($1,$2,statement_timestamp(),statement_timestamp()+interval '15 minutes')`, digest, user); err != nil {
			return fmt.Errorf("issue API access: %w", err)
		}
		if err := recordAccess(ctx, tx, user, address, accessEntry); err != nil {
			return err
		}
		return panelAudit(ctx, tx, user, "signed_in", nil)
	})
}

func (s *AccountStore) AccessActor(ctx context.Context, digest []byte) (PanelActor, error) {
	a, err := scanPanelActor(s.pool.QueryRow(ctx, `SELECT `+panelAccountColumns+`, '{}'::text[]
		FROM users u JOIN account_access_sessions s ON s.user_id=u.id
		LEFT JOIN account_device_sessions f ON f.id=s.family_id AND f.user_id=u.id
		WHERE s.token_hash=$1 AND s.audience='account_api' AND s.expires_at>clock_timestamp()
		AND (s.family_id IS NULL OR (f.revoked_at IS NULL AND f.expires_at>clock_timestamp()))
		AND `+accountHolder, digest))
	if err != nil {
		return PanelActor{}, fmt.Errorf("read API access: %w", err)
	}
	return a, nil
}

// EndAccess has nothing to refuse: a User that can no longer hold a session, for
// example after a deletion in another phone, has already left.
func (s *AccountStore) EndAccess(ctx context.Context, digest []byte, address string) error {
	return pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		var user, family string
		err := tx.QueryRow(ctx, `SELECT user_id::text,COALESCE(family_id::text,'') FROM account_access_sessions WHERE token_hash=$1`, digest).Scan(&user, &family)
		if err == pgx.ErrNoRows {
			return nil
		}
		if err != nil {
			return fmt.Errorf("read logout access: %w", err)
		}
		if err := deviceUser(ctx, tx, user); errors.Is(err, ErrNotFound) {
			return nil
		} else if err != nil {
			return err
		}
		if family != "" {
			if err := revokeDevice(ctx, tx, family, "logout"); err != nil {
				return err
			}
		}
		if _, err := tx.Exec(ctx, `DELETE FROM account_access_sessions WHERE token_hash=$1`, digest); err != nil {
			return fmt.Errorf("revoke API access: %w", err)
		}
		return recordAccess(ctx, tx, user, address, accessSignOut)
	})
}
