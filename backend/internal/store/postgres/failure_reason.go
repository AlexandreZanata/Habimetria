package postgres

import (
	"context"
	"errors"
	"fmt"

	"github.com/jackc/pgx/v5/pgconn"
)

// FailureReason names a failure for the log of the operator. It never quotes the
// error, whose text may carry a value of the person.
func FailureReason(err error) string {
	var refused *pgconn.PgError
	var connection *pgconn.ConnectError
	switch {
	case errors.As(err, &refused):
		return "database refused the operation, SQLSTATE " + refused.Code
	case errors.As(err, &connection):
		return "database unreachable"
	case errors.Is(err, context.DeadlineExceeded):
		return "database gave no answer in time"
	}
	for next := errors.Unwrap(err); next != nil; next = errors.Unwrap(err) {
		err = next
	}
	return fmt.Sprintf("database or service failure of type %T", err)
}
