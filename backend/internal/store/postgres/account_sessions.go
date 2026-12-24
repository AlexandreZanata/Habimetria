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
		return recordAccess(ctx, tx, user, address, accessEntry)
	})
}

func (s *AccountStore) AccessActor(ctx context.Context, digest []byte) (Authority, error) {
	a := Authority{Access: digest}
	var err error
	a.PanelActor, err = scanPanelActor(s.pool.QueryRow(ctx, `SELECT `+panelAccountColumns+`, '{}'::text[], COALESCE(s.family_id::text,'')
		FROM users u JOIN account_access_sessions s ON s.user_id=u.id
		LEFT JOIN account_device_sessions f ON f.id=s.family_id AND f.user_id=u.id
		WHERE s.token_hash=$1 AND s.audience='account_api' AND s.expires_at>clock_timestamp()
		AND (s.family_id IS NULL OR (f.revoked_at IS NULL AND f.expires_at>clock_timestamp()))
		AND `+accountHolder, digest), &a.Family)
	if err != nil {
		return Authority{}, fmt.Errorf("read API access: %w", err)
	}
	return a, nil
}

// EndAccess has nothing to refuse: a User that can no longer hold a session, for
// example after a deletion in another phone, has already left.
func (s *AccountStore) EndAccess(ctx context.Context, by Authority, address string) error {
	return pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		if err := deviceUser(ctx, tx, by.ID); errors.Is(err, ErrNotFound) {
			return nil
		} else if err != nil {
			return err
		}
		if by.Family != "" {
			return endDevice(ctx, tx, by.ID, by.Family, address)
		}
		tag, err := tx.Exec(ctx, `DELETE FROM account_access_sessions WHERE token_hash=$1`, by.Access)
		if err != nil {
			return fmt.Errorf("revoke API access: %w", err)
		}
		if tag.RowsAffected() == 0 {
			return nil
		}
		return recordAccess(ctx, tx, by.ID, address, accessSignOut)
	})
}
