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

// recordAccess belongs to the transaction it describes: no access without its
// record, and no record of an access that did not happen. An entry is written
// only here and never in the audit, which cannot forget it after six months.
func recordAccess(ctx context.Context, tx pgx.Tx, user, address, kind string) error {
	if _, err := tx.Exec(ctx, expiredAccessRecords); err != nil {
		return fmt.Errorf("expire access records: %w", err)
	}
	if _, err := tx.Exec(ctx, `INSERT INTO account_access_records(user_id,source,kind) VALUES($1,$2::inet,$3)`, user, address, kind); err != nil {
		return fmt.Errorf("record account access: %w", err)
	}
	return nil
}
