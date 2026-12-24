package googleidentity

import (
	"errors"
	"strings"

	"github.com/golang-jwt/jwt/v5"
)

// rejection is an ErrRejected that names the rule. It is a fixed text for the
// log of the operator, for example when the client id is the wrong one: it
// quotes nothing of the token, and who sent the token is never told.
type rejection string

func (r rejection) Error() string      { return ErrRejected.Error() + ": " + string(r) }
func (rejection) Is(target error) bool { return target == ErrRejected }

// refusal names the rule behind an error of the library, whose own text may
// quote the token.
func refusal(err error) error {
	for _, rule := range []struct {
		cause error
		name  rejection
	}{
		{jwt.ErrTokenUnverifiable, "unknown key"},
		{jwt.ErrTokenSignatureInvalid, "algorithm or signature"},
		{jwt.ErrTokenExpired, "expired"},
		{jwt.ErrTokenUsedBeforeIssued, "issued in the future"},
	} {
		if errors.Is(err, rule.cause) {
			return rule.name
		}
	}
	return rejection("form")
}

// Reason is safe to log: a fixed kind and, when Google's keys could not be read,
// the cause. The keys are the same for everybody, so it says nothing of a person.
func Reason(err error) (kind, detail string) {
	var refused rejection
	switch {
	case errors.As(err, &refused):
		return refused.Error(), ""
	case errors.Is(err, ErrRejected):
		return ErrRejected.Error(), ""
	}
	_, detail, _ = strings.Cut(err.Error(), ErrUnavailable.Error()+": ")
	return ErrUnavailable.Error(), detail
}
