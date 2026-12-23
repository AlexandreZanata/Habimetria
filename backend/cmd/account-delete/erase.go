package main

import (
	"context"
	"errors"
	"fmt"
	"io"
	"time"

	"vault/internal/service/account"
	"vault/internal/store/postgres"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5/pgxpool"
)

func find(email string) command {
	return func(ctx context.Context, d *account.Deletion, _ *pgxpool.Pool, output io.Writer) error {
		a, err := d.Find(ctx, email)
		if errors.Is(err, postgres.ErrNotFound) {
			return fmt.Errorf("%w: no account has this e-mail now; it may be stored with an older one", errRefused)
		}
		if err != nil {
			return errors.New("the search failed")
		}
		last := "unknown"
		if a.LastAccess != nil {
			last = a.LastAccess.UTC().Format(time.RFC3339)
		}
		_, err = fmt.Fprintf(output, "id: %s\ncreated: %s\nlast access: %s\nstate: %s\n",
			a.ID, a.Created.UTC().Format(time.RFC3339), last, state(a))
		return err
	}
}

// state puts first what prevents the deletion.
func state(a postgres.AccountSummary) string {
	switch {
	case a.Staff:
		return "team account, cannot be erased here"
	case a.Hosted:
		return "owns hosted properties, cannot be erased here"
	case a.Pending:
		return "waiting for e-mail verification"
	case !a.Active:
		return "suspended"
	default:
		return "active"
	}
}

func erase(id string) (command, error) {
	if _, err := uuid.Parse(id); err != nil {
		return nil, errUsage
	}
	return func(ctx context.Context, d *account.Deletion, _ *pgxpool.Pool, output io.Writer) error {
		err := d.ByOperator(ctx, id)
		for _, refusal := range []error{postgres.ErrNotFound, postgres.ErrAccountDeleted, postgres.ErrAccountStaff, postgres.ErrHostedData} {
			if errors.Is(err, refusal) {
				return fmt.Errorf("%w: %w", errRefused, refusal)
			}
		}
		if err != nil {
			return errors.New("the deletion failed and changed nothing")
		}
		_, err = fmt.Fprintln(output, "erased: 1")
		return err
	}, nil
}

func inactive(months int) command {
	return func(ctx context.Context, d *account.Deletion, _ *pgxpool.Pool, output io.Writer) error {
		result, err := d.Unused(ctx, months)
		return report(output, result, err)
	}
}

// report prints what was done even when the work stopped in the middle.
func report(output io.Writer, result account.ErasedAccounts, failure error) error {
	if _, err := fmt.Fprintf(output, "erased: %d\nalready erased: %d\nabsent: %d\nkept: %d\n",
		result.Erased, result.Already, result.Absent, len(result.Kept)); err != nil {
		return err
	}
	for _, id := range result.Kept {
		if _, err := fmt.Fprintln(output, "kept id:", id); err != nil {
			return err
		}
	}
	if failure != nil {
		return errors.New("the work stopped before the end; run it again")
	}
	if len(result.Kept) != 0 {
		return fmt.Errorf("%w: team accounts or hosted properties", errRefused)
	}
	return nil
}
