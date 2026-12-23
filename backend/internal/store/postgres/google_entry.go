package postgres

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5"
)

var ErrEmailInUse = errors.New("email belongs to another account")

// GoogleIdentity comes from a token the caller already verified. NonceDigest
// names that token, which could be accepted until UsableUntil.
type GoogleIdentity struct {
	Subject, Email, Name string
	NonceDigest          []byte
	UsableUntil          time.Time
}

// StartGoogleDevice finds or creates the User of a Google Account and opens its
// device session, all or nothing.
func (s *AccountStore) StartGoogleDevice(ctx context.Context, identity GoogleIdentity, id string, access, refresh []byte, device Device, address string) (DeviceGrant, error) {
	grant := DeviceGrant{ID: id}
	err := pgx.BeginFunc(ctx, s.pool, func(tx pgx.Tx) error {
		if _, err := tx.Exec(ctx, `LOCK TABLE users IN ROW EXCLUSIVE MODE`); err != nil {
			return fmt.Errorf("lock google identity table: %w", err)
		}
		user, created, err := googleUser(ctx, tx, identity)
		if err != nil {
			return err
		}
		grant.User = user
		if err := useGoogleToken(ctx, tx, identity); err != nil {
			return err
		}
		if !created {
			// Before the session: a changed e-mail ends every session of the User.
			if err := refreshGoogleUser(ctx, tx, user, identity); err != nil {
				return err
			}
		}
		return openDevice(ctx, tx, &grant, access, refresh, device, address, true)
	})
	return grant, err
}

// googleUser locks the User of this identity or creates it. The winner of a
// race (the same first entry twice, or a deletion this entry waited for) is
// visible only to the next statement, so the search repeats before refusing.
func googleUser(ctx context.Context, tx pgx.Tx, identity GoogleIdentity) (string, bool, error) {
	var refused error
	for range 3 {
		var user string
		var allowed bool
		err := tx.QueryRow(ctx, `SELECT u.id::text,u.panel_active AND u.panel_role='user' AND u.deleted_at IS NULL
			FROM users u JOIN account_google_identities g ON g.user_id=u.id WHERE g.google_sub=$1 FOR UPDATE OF u`, identity.Subject).Scan(&user, &allowed)
		if err == nil && allowed {
			return user, false, nil
		}
		if err == nil {
			refused = ErrNotFound
			continue
		}
		if !errors.Is(err, pgx.ErrNoRows) {
			return "", false, fmt.Errorf("lock google identity: %w", err)
		}
		user, err = createGoogleUser(ctx, tx, identity)
		if !errors.Is(err, ErrEmailInUse) {
			return user, err == nil, err
		}
		refused = err
	}
	return "", false, refused
}

// createGoogleUser leaves nothing behind when the e-mail or the identity turns
// out to be taken, which is not yet a reason to refuse.
func createGoogleUser(ctx context.Context, tx pgx.Tx, identity GoogleIdentity) (string, error) {
	var user string
	err := pgx.BeginFunc(ctx, tx, func(step pgx.Tx) error {
		err := step.QueryRow(ctx, `INSERT INTO users(email,display_name) VALUES($1,$2)
			ON CONFLICT(email) DO NOTHING RETURNING id::text`, identity.Email, identity.Name).Scan(&user)
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrEmailInUse
		}
		if err != nil {
			return fmt.Errorf("create google account: %w", err)
		}
		tag, err := step.Exec(ctx, `INSERT INTO account_google_identities(google_sub,user_id) VALUES($1,$2)
			ON CONFLICT(google_sub) DO NOTHING`, identity.Subject, user)
		if err != nil {
			return fmt.Errorf("bind google identity: %w", err)
		}
		if tag.RowsAffected() != 1 {
			return ErrEmailInUse
		}
		return nil
	})
	return user, err
}

// useGoogleToken refuses a token already accepted. Expired rows wait a little
// longer, because the clock that accepts tokens is not the one of the database.
func useGoogleToken(ctx context.Context, tx pgx.Tx, identity GoogleIdentity) error {
	if _, err := tx.Exec(ctx, `DELETE FROM account_google_uses WHERE nonce_digest IN (SELECT nonce_digest FROM account_google_uses
		WHERE expires_at<=now()-interval '10 minutes' ORDER BY expires_at LIMIT 100 FOR UPDATE SKIP LOCKED)`); err != nil {
		return fmt.Errorf("expire google token uses: %w", err)
	}
	tag, err := tx.Exec(ctx, `INSERT INTO account_google_uses(nonce_digest,expires_at) VALUES($1,$2)
		ON CONFLICT DO NOTHING`, identity.NonceDigest, identity.UsableUntil)
	if err != nil {
		return fmt.Errorf("record google token use: %w", err)
	}
	if tag.RowsAffected() != 1 {
		return ErrNotFound
	}
	return nil
}
