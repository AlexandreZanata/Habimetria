package account

import (
	"errors"

	"vault/internal/googleidentity"
	"vault/internal/store/postgres"
)

var errNoSource = errors.New("request without a source address")

// FailureReason says why an operation had no answer or Google's word was
// refused, for the log of the operator and never for who asked. Kind is one of
// a few fixed texts; detail may be empty.
func FailureReason(err error) (kind, detail string) {
	switch {
	case errors.Is(err, errNoSource):
		return errNoSource.Error(), ""
	case errors.Is(err, googleidentity.ErrUnavailable), errors.Is(err, googleidentity.ErrRejected):
		var hidden unavailable
		if errors.As(err, &hidden) {
			err = hidden.cause
		}
		return googleidentity.Reason(err)
	}
	return postgres.FailureReason(err), ""
}
