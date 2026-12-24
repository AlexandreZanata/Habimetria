package postgres

import (
	"context"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5"
)

// AccountSummary is what the operator confirms with the person before erasing.
type AccountSummary struct {
	ID                             string
	Created                        time.Time
	LastAccess                     *time.Time
	Active, Pending, Staff, Hosted bool
}

// FindAccount reads the account that holds this address now, or ErrNotFound.
func (s *AccountStore) FindAccount(ctx context.Context, email string) (AccountSummary, error) {
	var a AccountSummary
	err := s.pool.QueryRow(ctx, `SELECT u.id::text,u.created_at,COALESCE(g.last_seen_at,
			(SELECT max(occurred_at) FROM (SELECT occurred_at FROM account_access_records WHERE user_id=u.id
				UNION ALL SELECT occurred_at FROM panel_audit WHERE actor_id=u.id AND event='signed_in') access)),
		u.panel_active,u.registration_started_at IS NOT NULL AND u.email_verified_at IS NULL,u.panel_role<>'user',
		EXISTS(SELECT 1 FROM properties WHERE owner_user_id=u.id)
		FROM users u LEFT JOIN account_google_identities g ON g.user_id=u.id
		WHERE u.email=$1 AND u.deleted_at IS NULL`, email).
		Scan(&a.ID, &a.Created, &a.LastAccess, &a.Active, &a.Pending, &a.Staff, &a.Hosted)
	return a, panelMissing(err)
}

// UnusedAccounts pages through the accounts with Google that nobody used for
// this many months. EraseAccount checks each one again.
func (s *AccountStore) UnusedAccounts(ctx context.Context, months int, after string) ([]string, error) {
	rows, err := s.pool.Query(ctx, `SELECT user_id::text FROM account_google_identities
		WHERE last_seen_at<now()-make_interval(months=>$1) AND user_id>$2 ORDER BY user_id LIMIT 100`, months, after)
	if err != nil {
		return nil, fmt.Errorf("list unused accounts: %w", err)
	}
	return pgx.CollectRows(rows, pgx.RowTo[string])
}

type DeletedAccount struct {
	ID string
	At time.Time
}

func (s *AccountStore) DeletedAccounts(ctx context.Context) ([]DeletedAccount, error) {
	rows, err := s.pool.Query(ctx, `SELECT id::text,deleted_at FROM users WHERE deleted_at IS NOT NULL ORDER BY deleted_at,id`)
	if err != nil {
		return nil, fmt.Errorf("list deleted accounts: %w", err)
	}
	return pgx.CollectRows(rows, pgx.RowToStructByPos[DeletedAccount])
}
