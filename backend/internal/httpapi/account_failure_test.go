package httpapi

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"testing/synctest"
	"time"

	"vault/internal/googleidentity"
)

func TestFailureLogPausesAndCounts(t *testing.T) {
	lines := operatorLog(t)
	synctest.Test(t, func(*testing.T) {
		var l failureLog
		r := httptest.NewRequest(http.MethodGet, "/api/v1/account/sessions/private-id", nil)
		r.Pattern = "GET /api/v1/account/sessions/{id}"
		down := errors.Join(googleidentity.ErrUnavailable)
		for range 5 {
			l.note(r, down)
		}
		l.note(r, googleidentity.ErrRejected) // Another kind does not wait.
		l.note(r, context.Canceled)
		time.Sleep(failurePause)
		l.note(r, errors.New("private@example.test"))
		l.note(r, down)
	})
	got := lines.String()
	if strings.Count(got, "\n") != 4 || strings.Count(got, "google identity unavailable") != 2 || !strings.Contains(got, "(4 more since the last line)") {
		t.Errorf("unexpected log:\n%s", got)
	}
	if strings.Contains(got, "private") {
		t.Errorf("the log quotes the request:\n%s", got)
	}
}
