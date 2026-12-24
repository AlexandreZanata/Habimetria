package account

import (
	"context"
	"errors"

	"vault/internal/googleidentity"
	"vault/internal/store/postgres"

	"github.com/google/uuid"
)

// GoogleVerifier decides whether an ID token proves who is entering.
type GoogleVerifier interface {
	Verify(ctx context.Context, idToken, nonce string) (googleidentity.Identity, error)
}

type GoogleEntry struct {
	store    *postgres.AccountStore
	verifier GoogleVerifier
}

func NewGoogleEntry(store *postgres.AccountStore, verifier GoogleVerifier) (*GoogleEntry, error) {
	if store == nil || verifier == nil {
		return nil, ErrInput
	}
	return &GoogleEntry{store, verifier}, nil
}

// refusedToken is the same as an unknown account for who asked, and keeps the
// reason for the log.
type refusedToken struct{ cause error }

func (refusedToken) Error() string     { return postgres.ErrNotFound.Error() }
func (e refusedToken) Unwrap() []error { return []error{postgres.ErrNotFound, e.cause} }

// Enter opens a device session for the User of this Google Account. Address is
// where the request came from, for the access record.
func (s *GoogleEntry) Enter(ctx context.Context, idToken, nonce string, device Device, address string) (DevicePair, error) {
	device, err := validateDevice(device)
	if err != nil {
		return DevicePair{}, err
	}
	identity, err := s.verifier.Verify(ctx, idToken, nonce)
	if errors.Is(err, googleidentity.ErrRejected) {
		return DevicePair{}, refusedToken{err}
	}
	if err != nil {
		return DevicePair{}, unavailable{err}
	}
	tokens := newDeviceTokens()
	grant, err := s.store.StartGoogleDevice(ctx, postgres.GoogleIdentity{
		Subject: identity.Subject, Email: identity.Email, Name: identity.Name,
		NonceDigest: identity.NonceDigest[:], UsableUntil: identity.UsableUntil,
	}, uuid.NewString(), tokens.accessHash, tokens.refreshHash, device, address)
	if err != nil {
		return DevicePair{}, err
	}
	return tokens.pair(grant), nil
}
