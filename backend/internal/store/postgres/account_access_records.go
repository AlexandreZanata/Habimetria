package postgres

import (
	"context"
	"fmt"

	"github.com/jackc/pgx/v5"
)

// Kinds of access kept for the six months of the law.
const (
	accessEntry    = "entry"
	accessRenewal  = "renewal"
	accessSignOut  = "sign_out"
	accessDeletion = "deletion"
)

const expiredAccessRecords = `DELETE FROM account_access_records WHERE id IN (SELECT id FROM account_access_records
	WHERE occurred_at<=now()-interval '6 months' ORDER BY occurred_at LIMIT 100 FOR UPDATE SKIP LOCKED)`

// recordAccess belongs to the transaction it describes: no access without its
// record, and no record of an access that did not happen.
func recordAccess(ctx context.Context, tx pgx.Tx, user, address, kind string) error {
	if _, err := tx.Exec(ctx, expiredAccessRecords); err != nil {
		return fmt.Errorf("expire access records: %w", err)
	}
	if _, err := tx.Exec(ctx, `INSERT INTO account_access_records(user_id,source,kind) VALUES($1,$2::inet,$3)`, user, address, kind); err != nil {
		return fmt.Errorf("record account access: %w", err)
	}
	return nil
}

// PruneAccessRecords ends the six months also while nobody uses the service.
func (s *AccountStore) PruneAccessRecords(ctx context.Context) error {
	for {
		tag, err := s.pool.Exec(ctx, expiredAccessRecords)
		if err != nil {
			return fmt.Errorf("prune access records: %w", err)
		}
		if tag.RowsAffected() == 0 {
			return nil
		}
	}
}
