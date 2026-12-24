package main

import (
	"context"
	"errors"
	"flag"
	"fmt"
	"io"
	"os"
	"time"

	"vault/internal/service/account"
	"vault/internal/store/postgres"

	"github.com/jackc/pgx/v5/pgxpool"
)

// Exit codes. A script may trust only exitDone.
const (
	exitDone    = 0
	exitFailed  = 1 // stopped in the middle or before; run it again
	exitUsage   = 2
	exitRefused = 3 // it ran, and at least one account was not found or not erased
)

const usage = `usage:
  account-delete find -email ADDRESS
  account-delete export -id ID
  account-delete erase -id ID
  account-delete inactive -months MONTHS
  account-delete deleted
  account-delete replay -file FILE
`

var (
	errUsage   = errors.New("invalid options")
	errRefused = errors.New("not erased")
)

// workLimit ends a command that waits for a database that no longer answers, so
// that scheduled runs do not pile up. What it did stays done.
var workLimit = 5 * time.Minute

type command func(ctx context.Context, d *account.Deletion, pool *pgxpool.Pool, output io.Writer) error

func run(ctx context.Context, args []string, output, problems io.Writer) int {
	work, err := parse(args)
	if err != nil {
		if errors.Is(err, errUsage) {
			fmt.Fprint(problems, usage)
			return exitUsage
		}
		fmt.Fprintln(problems, "account-delete:", err)
		return exitFailed
	}
	// Never the development default: these commands act on real accounts.
	database := os.Getenv("DATABASE_URL")
	if database == "" {
		fmt.Fprintln(problems, "account-delete: DATABASE_URL is not set; nothing was erased")
		return exitFailed
	}
	ctx, stop := context.WithTimeout(ctx, workLimit)
	defer stop()
	openCtx, cancel := context.WithTimeout(ctx, 10*time.Second)
	defer cancel()
	pool, err := postgres.Open(openCtx, database)
	if err != nil {
		// The reason would name the server and its user.
		fmt.Fprintln(problems, "account-delete: database unavailable; nothing was erased")
		return exitFailed
	}
	defer pool.Close()
	err = work(ctx, account.NewDeletion(postgres.NewAccountStore(pool)), pool, output)
	switch {
	case errors.Is(err, errRefused):
		fmt.Fprintln(problems, "account-delete:", err)
		return exitRefused
	case err != nil:
		fmt.Fprintln(problems, "account-delete:", err)
		return exitFailed
	}
	return exitDone
}

func parse(args []string) (command, error) {
	if len(args) == 0 {
		return nil, errUsage
	}
	flags := flag.NewFlagSet(args[0], flag.ContinueOnError)
	flags.SetOutput(io.Discard)
	email, id, file, months := new(string), new(string), new(string), new(int)
	switch args[0] {
	case "find":
		email = flags.String("email", "", "")
	case "export", "erase":
		id = flags.String("id", "", "")
	case "inactive":
		months = flags.Int("months", 0, "")
	case "replay":
		file = flags.String("file", "", "")
	case "deleted":
	default:
		return nil, errUsage
	}
	if flags.Parse(args[1:]) != nil || flags.NArg() != 0 {
		return nil, errUsage
	}
	switch {
	case *email != "":
		return find(*email), nil
	case *id != "" && args[0] == "export":
		return export(*id)
	case *id != "":
		return erase(*id)
	case *months > 0:
		return inactive(*months), nil
	case *file != "":
		return replay(*file)
	case args[0] == "deleted":
		return deleted, nil
	}
	return nil, errUsage
}
