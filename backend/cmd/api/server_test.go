package main

import (
	"context"
	"io"
	"net"
	"net/http"
	"testing"
	"time"
)

func listen(t *testing.T) net.Listener {
	t.Helper()
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	return listener
}

func TestServerLimitsEveryPhase(t *testing.T) {
	srv := newServer(http.NotFoundHandler())
	for name, limit := range map[string]time.Duration{
		"header": srv.ReadHeaderTimeout, "read": srv.ReadTimeout, "write": srv.WriteTimeout, "idle": srv.IdleTimeout,
	} {
		if limit <= 0 {
			t.Errorf("no %s timeout: a stalled client would hold its connection forever", name)
		}
	}
	if srv.MaxHeaderBytes <= 0 || srv.WriteTimeout <= srv.ReadTimeout {
		t.Error("the write limit also covers reading the body and must be the longer one")
	}
}

func TestShutdownFinishesTheRequestInProgress(t *testing.T) {
	started, finish := make(chan struct{}), make(chan struct{})
	srv := newServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		close(started)
		<-finish
		_, _ = io.WriteString(w, "complete")
	}))
	listener := listen(t)
	ctx, stop := context.WithCancel(context.Background())
	defer stop()
	served := make(chan error, 1)
	go func() { served <- serve(ctx, srv, listener, time.Minute) }()
	body := make(chan string, 1)
	go func() {
		response, err := http.Get("http://" + listener.Addr().String())
		if err != nil {
			body <- err.Error()
			return
		}
		defer response.Body.Close()
		data, _ := io.ReadAll(response.Body)
		body <- string(data)
	}()
	<-started
	stop()
	close(finish)
	if got := <-body; got != "complete" {
		t.Fatalf("shutdown interrupted a request: %q", got)
	}
	if err := <-served; err != nil {
		t.Fatalf("clean shutdown reported: %v", err)
	}
}

func TestServeReportsFailures(t *testing.T) {
	closed := listen(t)
	if err := closed.Close(); err != nil {
		t.Fatal(err)
	}
	if err := serve(context.Background(), newServer(http.NotFoundHandler()), closed, time.Second); err == nil {
		t.Fatal("a dead listener looked like a running server")
	}

	started, release := make(chan struct{}), make(chan struct{})
	defer close(release)
	srv := newServer(http.HandlerFunc(func(http.ResponseWriter, *http.Request) {
		close(started)
		<-release
	}))
	listener := listen(t)
	ctx, stop := context.WithCancel(context.Background())
	defer stop()
	served := make(chan error, 1)
	go func() { served <- serve(ctx, srv, listener, 10*time.Millisecond) }()
	go func() {
		if response, err := http.Get("http://" + listener.Addr().String()); err == nil {
			_ = response.Body.Close()
		}
	}()
	<-started
	stop()
	if err := <-served; err == nil {
		t.Fatal("a request past the grace period was reported as a clean shutdown")
	}
}
