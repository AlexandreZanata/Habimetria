package postgres

import (
	"context"
	"errors"
	"fmt"

	"github.com/jackc/pgx/v5"
)

// refreshGoogleUser follows the Google Account in what it knows better. An
// absent name keeps the former one, and so does an e-mail of another User.
func refreshGoogleUser(ctx context.Context, tx pgx.Tx, user string, identity GoogleIdentity) error {
	if _, err := tx.Exec(ctx, `UPDATE users SET display_name=$2 WHERE id=$1 AND $2<>'' AND display_name<>$2`, user, identity.Name); err != nil {
		return fmt.Errorf("refresh google name: %w", err)
	}
	// It looks first, because PostgreSQL writes a refused address in its own log.
	// In a savepoint, so that one taken at this instant does not end the entry.
	err := pgx.BeginFunc(ctx, tx, func(step pgx.Tx) error {
		_, err := step.Exec(ctx, `UPDATE users SET email=$2 WHERE id=$1 AND email<>$2
			AND NOT EXISTS(SELECT 1 FROM users taken WHERE taken.email=$2 AND taken.id<>$1)`, user, identity.Email)
		return panelUnique(err)
	})
	if err != nil && !errors.Is(err, ErrPanelEmailTaken) {
		return fmt.Errorf("refresh google email: %w", err)
	}
	return googleSeen(ctx, tx, user)
}

// googleSeen counts an entry or renewal as use of the account. A User with a
// password has no row here.
func googleSeen(ctx context.Context, tx pgx.Tx, user string) error {
	if _, err := tx.Exec(ctx, `UPDATE account_google_identities SET last_seen_at=clock_timestamp() WHERE user_id=$1`, user); err != nil {
		return fmt.Errorf("record google account use: %w", err)
	}
	return nil
}
