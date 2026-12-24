package postgres

import (
	"context"
	"fmt"
)

// Rows that passed their deadline. Each request takes a few of its kind away,
// and the daily command the rest: a quiet service has no requests.
const (
	expiredAccessRecords = `DELETE FROM account_access_records WHERE id IN (SELECT id FROM account_access_records
		WHERE occurred_at<=now()-interval '6 months' ORDER BY occurred_at LIMIT 100 FOR UPDATE SKIP LOCKED)`
	expiredDevices = `DELETE FROM account_device_sessions WHERE id IN (SELECT id FROM account_device_sessions
		WHERE expires_at<=clock_timestamp() ORDER BY expires_at,id FOR UPDATE SKIP LOCKED LIMIT 100)`
	expiredCounters = `DELETE FROM panel_login_limits WHERE key_hash IN (SELECT key_hash FROM panel_login_limits
		WHERE expires_at<=now() ORDER BY expires_at LIMIT 100 FOR UPDATE SKIP LOCKED)`
	// A little longer: the clock that accepts tokens is not the one of the database.
	expiredGoogleUses = `DELETE FROM account_google_uses WHERE nonce_digest IN (SELECT nonce_digest FROM account_google_uses
		WHERE expires_at<=now()-interval '10 minutes' ORDER BY expires_at LIMIT 100 FOR UPDATE SKIP LOCKED)`
)

// PruneExpired ends every deadline also while nobody uses the service.
func (s *AccountStore) PruneExpired(ctx context.Context) error {
	for _, expired := range []string{expiredAccessRecords, expiredDevices, expiredCounters, expiredGoogleUses} {
		for {
			tag, err := s.pool.Exec(ctx, expired)
			if err != nil {
				return fmt.Errorf("prune expired rows: %w", err)
			}
			if tag.RowsAffected() == 0 {
				break
			}
		}
	}
	return nil
}

// ReleaseErased ends the former versions of rows that hold data of a person,
// which PostgreSQL keeps in its files until a VACUUM. On its own it waits for
// dozens of changes, which a small service may take months to reach.
func (s *AccountStore) ReleaseErased(ctx context.Context) error {
	if _, err := s.pool.Exec(ctx, `VACUUM users,account_google_identities,account_device_sessions,
		account_access_records,panel_login_limits`); err != nil {
		return fmt.Errorf("release erased rows: %w", err)
	}
	return nil
}
