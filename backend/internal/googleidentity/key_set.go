package googleidentity

import (
	"context"
	"crypto/rsa"
	"fmt"
	"net/http"
	"sync"
	"time"
)

const (
	fetchTimeout = 5 * time.Second
	// An unknown key id is a new key of Google or an invention of the caller.
	unknownKeyPause = time.Minute
	// Without a valid key nobody can enter, so a failure is tried again sooner.
	noKeysPause = 5 * time.Second
)

// keySet keeps Google's keys in memory while they are valid.
type keySet struct {
	client  *http.Client
	address string
	clock   func() time.Time

	mu         sync.Mutex
	keys       map[string]*rsa.PublicKey
	validUntil time.Time
	fetchedAt  time.Time     // End of the last fetch, good or not.
	failure    error         // Of the last fetch.
	running    chan struct{} // Closed when the fetch in course ends.
}

func newKeySet(client *http.Client, address string, clock func() time.Time) *keySet {
	direct := *client
	// Google answers at this address; another one would not be Google's word.
	direct.CheckRedirect = func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse }
	return &keySet{client: &direct, address: address, clock: clock}
}

// find waits for at most one fetch, shared with everybody who needs it.
func (s *keySet) find(ctx context.Context, kid string) (*rsa.PublicKey, error) {
	s.mu.Lock()
	key := s.valid(kid)
	if key == nil && s.running == nil && s.mayFetch() {
		s.running = make(chan struct{})
		go s.refresh()
	}
	running := s.running
	s.mu.Unlock()
	if key != nil {
		return key, nil
	}
	if running != nil {
		select {
		case <-running:
		case <-ctx.Done():
			return nil, fmt.Errorf("%w: wait for keys: %w", ErrUnavailable, ctx.Err())
		}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if key := s.valid(kid); key != nil {
		return key, nil
	}
	if s.failure != nil {
		return nil, fmt.Errorf("%w: %w", ErrUnavailable, s.failure)
	}
	return nil, ErrRejected
}

func (s *keySet) valid(kid string) *rsa.PublicKey {
	if !s.clock().Before(s.validUntil) {
		return nil
	}
	return s.keys[kid]
}

func (s *keySet) mayFetch() bool {
	now, pause := s.clock(), noKeysPause
	if now.Before(s.validUntil) {
		pause = unknownKeyPause
	}
	return s.fetchedAt.IsZero() || now.Sub(s.fetchedAt) >= pause
}

// refresh has its own deadline: the caller who started it may give up while
// others wait. A failure leaves the former keys until their own end.
func (s *keySet) refresh() {
	started := s.clock()
	ctx, cancel := context.WithTimeout(context.Background(), fetchTimeout)
	defer cancel()
	keys, lifetime, err := s.fetch(ctx)

	s.mu.Lock()
	defer s.mu.Unlock()
	if err == nil {
		s.keys, s.validUntil = keys, started.Add(lifetime)
	}
	s.fetchedAt, s.failure = s.clock(), err
	close(s.running)
	s.running = nil
}
