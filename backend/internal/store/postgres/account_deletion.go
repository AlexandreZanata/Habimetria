package postgres

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5"
)

var (
	ErrAccountDeleted = errors.New("account already deleted")
	ErrAccountStaff   = errors.New("account belongs to the team")
	ErrAccountUsed    = errors.New("account was used in the period")
	ErrHostedData     = errors.New("account owns hosted properties")
)

// AccountErasure is one deletion. Holder and Address are empty when the operator
// asked, because that is not an access of the person. At repeats the instant of
// a deletion that a restored copy lost. Holder and UnusedMonths, when set, still
// have to be true once the User is locked.
type AccountErasure struct {
	User, Address string
	Holder        *Authority
	At            *time.Time
	UnusedMonths  int
}

// erasedTables hold everything else that points to a User. Sessions go before
// the User changes: its triggers would lock the same rows in another order.
var erasedTables = []string{
	"account_google_identities", "account_device_sessions", "account_access_sessions",
	"account_password_recoveries", "account_verifications", "account_mail_outbox",
	"panel_sessions", "panel_access_links",
}

// EraseAccount deletes an ordinary account or changes nothing. Its row stays
// without personal data, because the immutable audit points to it.
func (s *AccountStore) EraseAccount(ctx context.Context, e AccountErasure) error {
	return pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		if err := lockErasable(ctx, tx, e); err != nil {
			return err
		}
		for _, table := range erasedTables {
			if _, err := tx.Exec(ctx, `DELETE FROM `+table+` WHERE user_id=$1`, e.User); err != nil {
				return fmt.Errorf("erase %s: %w", table, err)
			}
		}
		if _, err := tx.Exec(ctx, `UPDATE users SET email='deleted-'||id::text||'@deleted.invalid',display_name='',
			panel_active=false,panel_managed=false,panel_password=NULL,registration_started_at=NULL,email_verified_at=NULL,
			deleted_at=COALESCE($2,clock_timestamp()) WHERE id=$1`, e.User, e.At); err != nil {
			return fmt.Errorf("close deleted account: %w", err)
		}
		if e.Address != "" {
			if err := recordAccess(ctx, tx, e.User, e.Address, accessDeletion); err != nil {
				return err
			}
		}
		return panelAudit(ctx, tx, e.User, "account_deleted", &e.User)
	})
}

func lockErasable(ctx context.Context, tx pgx.Tx, e AccountErasure) error {
	if _, err := tx.Exec(ctx, `LOCK TABLE users IN ROW EXCLUSIVE MODE`); err != nil {
		return fmt.Errorf("lock deletion identity table: %w", err)
	}
	var staff, deleted bool
	err := tx.QueryRow(ctx, `SELECT panel_role<>'user',deleted_at IS NOT NULL FROM users WHERE id=$1 FOR UPDATE`, e.User).Scan(&staff, &deleted)
	switch {
	case err != nil:
		return panelMissing(err)
	case deleted:
		return ErrAccountDeleted
	case e.Holder != nil:
		if holds, err := e.Holder.holds(ctx, tx); err != nil {
			return err
		} else if !holds {
			return ErrSessionEnded
		}
	case staff:
		return ErrAccountStaff
	}
	// Only now: a Property or an entry that held the User is visible here.
	var hosted, used bool
	if err := tx.QueryRow(ctx, `SELECT EXISTS(SELECT 1 FROM properties WHERE owner_user_id=$1),
		$2>0 AND NOT EXISTS(SELECT 1 FROM account_google_identities WHERE user_id=$1
			AND last_seen_at<now()-make_interval(months=>$2::int))`, e.User, e.UnusedMonths).Scan(&hosted, &used); err != nil {
		return fmt.Errorf("check deletion limits: %w", err)
	}
	if hosted {
		return ErrHostedData
	}
	if used {
		return ErrAccountUsed
	}
	return nil
}
