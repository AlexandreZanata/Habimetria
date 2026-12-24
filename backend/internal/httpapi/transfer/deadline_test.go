package transfer

import (
	"errors"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"
)

type connection struct {
	http.ResponseWriter
	read, write time.Time
	failure     error
}

func (c *connection) SetReadDeadline(at time.Time) error  { c.read = at; return c.failure }
func (c *connection) SetWriteDeadline(at time.Time) error { c.write = at; return c.failure }

// A wrapper that exposes Unwrap must not hide the connection.
type wrapper struct{ http.ResponseWriter }

func (w wrapper) Unwrap() http.ResponseWriter { return w.ResponseWriter }

func TestAllowExtendsBothDirections(t *testing.T) {
	c := &connection{ResponseWriter: httptest.NewRecorder()}
	before := time.Now()
	Allow(wrapper{c})
	if c.read.Before(before.Add(Time)) || !c.read.Equal(c.write) {
		t.Fatalf("deadlines not extended together: read %v, write %v", c.read, c.write)
	}
}

func TestAllowKeepsTheRequestRunning(t *testing.T) {
	Allow(httptest.NewRecorder())
	c := &connection{ResponseWriter: httptest.NewRecorder(), failure: errors.New("closed connection")}
	Allow(c)
	if c.write.IsZero() {
		t.Fatal("a read deadline failure skipped the write deadline")
	}
}
