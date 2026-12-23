package main

import (
	"bufio"
	"bytes"
	"context"
	"errors"
	"fmt"
	"io"
	"os"
	"strings"
	"time"

	"vault/internal/service/account"
	"vault/internal/store/postgres"
	"vault/migrations"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5/pgxpool"
)

// deleted prints one "id instant" per line, which is what replay reads.
func deleted(ctx context.Context, d *account.Deletion, _ *pgxpool.Pool, output io.Writer) error {
	list, err := d.Deleted(ctx)
	if err != nil {
		return errors.New("the list failed; keep the former file")
	}
	lines := bufio.NewWriter(output)
	for _, a := range list {
		fmt.Fprintln(lines, a.ID, a.At.UTC().Format(time.RFC3339Nano))
	}
	return lines.Flush()
}

// replay reads the whole file before it erases anything.
func replay(path string) (command, error) {
	content, err := os.ReadFile(path)
	if err != nil {
		return nil, errors.New("the file cannot be read; nothing was erased")
	}
	list, err := deletions(content)
	if err != nil {
		return nil, err
	}
	return func(ctx context.Context, d *account.Deletion, pool *pgxpool.Pool, output io.Writer) error {
		// The restored copy may be older than this program.
		if err := postgres.Apply(ctx, pool, migrations.FS); err != nil {
			return errors.New("the database could not be brought to this version; nothing was erased")
		}
		result, err := d.Replay(ctx, list)
		return report(output, result, err)
	}, nil
}

func deletions(content []byte) ([]postgres.DeletedAccount, error) {
	// An interrupted copy looks the same as "nobody was ever deleted".
	if len(content) == 0 {
		return nil, errors.New("the file is empty; nothing was erased")
	}
	if !bytes.HasSuffix(content, []byte("\n")) {
		return nil, errors.New("the file ends in the middle of a line; nothing was erased")
	}
	var list []postgres.DeletedAccount
	for i, line := range strings.Split(strings.TrimSuffix(string(content), "\n"), "\n") {
		id, instant, _ := strings.Cut(line, " ")
		parsed, idErr := uuid.Parse(id)
		at, atErr := time.Parse(time.RFC3339Nano, instant)
		if idErr != nil || atErr != nil {
			return nil, fmt.Errorf("line %d is not an id and an instant; nothing was erased", i+1)
		}
		list = append(list, postgres.DeletedAccount{ID: parsed.String(), At: at})
	}
	return list, nil
}
