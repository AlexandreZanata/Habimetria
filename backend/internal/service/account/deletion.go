package account

import (
	"context"
	"errors"

	"vault/internal/store/postgres"

	"github.com/google/uuid"
)

type Deletion struct{ store *postgres.AccountStore }

func NewDeletion(store *postgres.AccountStore) *Deletion { return &Deletion{store} }

// ByHolder deletes the account of an authenticated request, while the session
// that asked still holds it. An account deleted meanwhile has no session.
func (s *Deletion) ByHolder(ctx context.Context, by postgres.Authority, address string) error {
	if address == "" {
		return unavailable{errNoSource}
	}
	err := s.store.EraseAccount(ctx, postgres.AccountErasure{User: by.ID, Address: address, Holder: &by})
	if errors.Is(err, postgres.ErrAccountDeleted) {
		return postgres.ErrNotFound
	}
	return err
}

// ByOperator deletes one account after the operator confirmed it with the person.
func (s *Deletion) ByOperator(ctx context.Context, id string) error {
	parsed, err := uuid.Parse(id)
	if err != nil {
		return ErrInput
	}
	return s.store.EraseAccount(ctx, postgres.AccountErasure{User: parsed.String()})
}

func (s *Deletion) Find(ctx context.Context, email string) (postgres.AccountSummary, error) {
	return s.store.FindAccount(ctx, email)
}

// Export is everything held of one person, for a request of that person.
func (s *Deletion) Export(ctx context.Context, id string) (string, error) {
	return s.store.ExportAccount(ctx, id)
}

func (s *Deletion) Deleted(ctx context.Context) ([]postgres.DeletedAccount, error) {
	return s.store.DeletedAccounts(ctx)
}

// ErasedAccounts counts one batch command. Kept names the accounts that still
// need a decision of the operator.
type ErasedAccounts struct {
	Erased, Already, Absent int
	Kept                    []string
}

// Unused is the daily care: it ends every row that passed its deadline and the
// accounts with Google that nobody used for these months.
func (s *Deletion) Unused(ctx context.Context, months int) (ErasedAccounts, error) {
	var result ErasedAccounts
	if months < 1 {
		return result, ErrInput
	}
	if err := s.store.PruneExpired(ctx); err != nil {
		return result, err
	}
	after := uuid.Nil.String()
	for {
		ids, err := s.store.UnusedAccounts(ctx, months, after)
		if err != nil {
			return result, err
		}
		if len(ids) == 0 {
			return result, s.store.ReleaseErased(ctx)
		}
		for _, id := range ids {
			if err := s.count(ctx, &result, postgres.AccountErasure{User: id, UnusedMonths: months}); err != nil {
				return result, err
			}
		}
		after = ids[len(ids)-1]
	}
}

// Replay repeats, with their first instants, deletions that a restored copy of
// the database lost.
func (s *Deletion) Replay(ctx context.Context, deleted []postgres.DeletedAccount) (ErasedAccounts, error) {
	var result ErasedAccounts
	for _, d := range deleted {
		if err := s.count(ctx, &result, postgres.AccountErasure{User: d.ID, At: &d.At}); err != nil {
			return result, err
		}
	}
	return result, nil
}

func (s *Deletion) count(ctx context.Context, result *ErasedAccounts, erasure postgres.AccountErasure) error {
	err := s.store.EraseAccount(ctx, erasure)
	switch {
	case err == nil:
		result.Erased++
	case errors.Is(err, postgres.ErrAccountDeleted):
		result.Already++
	case errors.Is(err, postgres.ErrNotFound):
		result.Absent++
	case errors.Is(err, postgres.ErrAccountUsed):
		// Somebody entered after the list was read: nothing to decide.
	case errors.Is(err, postgres.ErrHostedData), errors.Is(err, postgres.ErrAccountStaff):
		result.Kept = append(result.Kept, erasure.User)
	default:
		return err
	}
	return nil
}
