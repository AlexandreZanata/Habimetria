package main

import (
	"context"
	"errors"
	"fmt"
	"io"

	"vault/internal/service/account"
	"vault/internal/store/postgres"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5/pgxpool"
)

// export answers a person who asked for all the data of the account.
func export(id string) (command, error) {
	if _, err := uuid.Parse(id); err != nil {
		return nil, errUsage
	}
	return func(ctx context.Context, d *account.Deletion, _ *pgxpool.Pool, output io.Writer) error {
		data, err := d.Export(ctx, id)
		if errors.Is(err, postgres.ErrNotFound) {
			return fmt.Errorf("%w: no account has this id", errRefused)
		}
		if err != nil {
			return errors.New("the data could not be read")
		}
		_, err = fmt.Fprintln(output, data)
		return err
	}, nil
}
