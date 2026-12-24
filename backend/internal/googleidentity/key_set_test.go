package googleidentity

import (
	"context"
	"errors"
	"net/http"
	"sync"
	"testing"
	"testing/synctest"
	"time"
)

func TestKeyRotation(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	verify := func(kid string) error {
		key := firstKey()
		if kid == "two" {
			key = secondKey()
		}
		_, err := v.Verify(t.Context(), good(t, kid, key, clock.now()), vectorNonce)
		return err
	}
	if err := verify("one"); err != nil {
		t.Fatal(err)
	}
	server.set(publish("max-age=3600", published("two", secondKey())))
	clock.advance(time.Minute - time.Second)
	if err := verify("two"); !errors.Is(err, ErrRejected) || server.fetches.Load() != 1 {
		t.Fatalf("within the minute: error %v, %d fetches", err, server.fetches.Load())
	}
	clock.advance(time.Second)
	if err := verify("two"); err != nil || server.fetches.Load() != 2 {
		t.Fatalf("after the minute: error %v, %d fetches", err, server.fetches.Load())
	}
	if err := verify("one"); !errors.Is(err, ErrRejected) || server.fetches.Load() != 2 {
		t.Fatalf("key no longer published: error %v, %d fetches", err, server.fetches.Load())
	}
}

func TestConcurrentUnknownKeysShareOneFetch(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	known, unknown := good(t, "one", firstKey(), clock.now()), good(t, "invented", secondKey(), clock.now())
	storm := func(token string, want error) {
		t.Helper()
		var callers sync.WaitGroup
		for range 40 {
			callers.Go(func() {
				if _, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, want) {
					t.Errorf("error %v, want %v", err, want)
				}
			})
		}
		callers.Wait()
	}
	storm(known, nil)
	if server.fetches.Load() != 1 {
		t.Fatalf("%d first fetches", server.fetches.Load())
	}
	clock.advance(time.Minute)
	storm(unknown, ErrRejected)
	if server.fetches.Load() != 2 {
		t.Fatalf("%d fetches after the storm", server.fetches.Load())
	}
}

func TestFetchSurvivesTheCallerWhoStartedIt(t *testing.T) {
	arrived, release := make(chan struct{}), make(chan struct{})
	server := newKeyServer(t, func(w http.ResponseWriter, r *http.Request) {
		close(arrived)
		<-release
		publish("max-age=3600", published("one", firstKey()))(w, r)
	})
	v, clock := testVerifier(t, server.URL)
	token := good(t, "one", firstKey(), clock.now())
	impatient, giveUp := context.WithCancel(t.Context())
	first, second := make(chan error, 1), make(chan error, 1)
	go func() { _, err := v.Verify(impatient, token, vectorNonce); first <- err }()
	<-arrived
	go func() { _, err := v.Verify(t.Context(), token, vectorNonce); second <- err }()
	giveUp()
	if err := <-first; !errors.Is(err, ErrUnavailable) || !errors.Is(err, context.Canceled) {
		t.Errorf("who gave up: %v", err)
	}
	close(release)
	if err := <-second; err != nil || server.fetches.Load() != 1 {
		t.Errorf("who waited: %v, %d fetches", err, server.fetches.Load())
	}
}

func TestGoogleDownWithoutKeys(t *testing.T) {
	server := newKeyServer(t, down)
	v, clock := testVerifier(t, server.URL)
	token := good(t, "one", firstKey(), clock.now())
	for range 3 {
		if got, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, ErrUnavailable) || got != (Identity{}) {
			t.Fatalf("error %v", err)
		}
	}
	if server.fetches.Load() != 1 {
		t.Errorf("%d fetches without a pause", server.fetches.Load())
	}
	server.set(publish("max-age=3600", published("one", firstKey())))
	clock.advance(noKeysPause)
	if _, err := v.Verify(t.Context(), token, vectorNonce); err != nil {
		t.Errorf("after Google came back: %v", err)
	}
}

func TestGoogleDownWithKeysInMemory(t *testing.T) {
	server := newKeyServer(t, publish("max-age=3600", published("one", firstKey())))
	v, clock := testVerifier(t, server.URL)
	if _, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce); err != nil {
		t.Fatal(err)
	}
	server.set(down)
	clock.advance(time.Hour - time.Second)
	// Nobody can say whether an unknown key is new, so nothing is decided.
	if _, err := v.Verify(t.Context(), good(t, "two", secondKey(), clock.now()), vectorNonce); !errors.Is(err, ErrUnavailable) {
		t.Errorf("unknown key: %v", err)
	}
	if _, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce); err != nil {
		t.Errorf("a failed refresh lost a valid key: %v", err)
	}
	clock.advance(time.Minute)
	if _, err := v.Verify(t.Context(), good(t, "one", firstKey(), clock.now()), vectorNonce); !errors.Is(err, ErrUnavailable) {
		t.Errorf("key used after its validity: %v", err)
	}
}

type silence struct{}

func (silence) RoundTrip(r *http.Request) (*http.Response, error) {
	<-r.Context().Done()
	return nil, r.Context().Err()
}

func TestSilentGoogleHasADeadline(t *testing.T) {
	token := good(t, "one", firstKey(), testStart)
	synctest.Test(t, func(t *testing.T) {
		v, err := New(testClient, &http.Client{Transport: silence{}}, (&testClock{}).now)
		if err != nil {
			t.Fatal(err)
		}
		started := time.Now()
		if _, err := v.Verify(t.Context(), token, vectorNonce); !errors.Is(err, ErrUnavailable) || time.Since(started) != fetchTimeout {
			t.Errorf("error %v after %v", err, time.Since(started))
		}
	})
}
