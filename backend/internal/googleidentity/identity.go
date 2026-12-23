// Package googleidentity decides whether a Google ID token proves who is
// entering. Contract: docs/03-architecture/google_sign_in.md.
package googleidentity

import (
	"errors"
	"fmt"
	"io"
	"time"
)

var (
	// ErrRejected covers every token that proves nothing, without the reason.
	ErrRejected = errors.New("google identity rejected")
	// ErrUnavailable means that Google's keys could not be read; nothing was decided.
	ErrUnavailable = errors.New("google identity unavailable")
)

// Identity is what a verified token says. Name may be empty.
type Identity struct {
	Subject, Email, Name string
	// NonceDigest identifies this token for the single use rule, until UsableUntil.
	NonceDigest [32]byte
	UsableUntil time.Time
}

// Format keeps personal data out of logs, whatever the verb.
func (Identity) Format(state fmt.State, _ rune) {
	_, _ = io.WriteString(state, "[google identity redacted]")
}
