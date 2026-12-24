package httpapi

import (
	"context"
	"errors"
	"fmt"
	"log"
	"net/http"
	"sync"
	"time"

	"vault/internal/service/account"
)

// failurePause keeps a failure that repeats from filling the log.
const failurePause = time.Minute

// failureLog tells the operator what the neutral answers hide: one line for
// each route and kind of failure, at most once in every pause.
type failureLog struct {
	mu     sync.Mutex
	last   map[string]time.Time
	hidden map[string]int
}

// note writes the route as registered, which holds no id, and a reason that
// quotes nothing of the request.
func (l *failureLog) note(r *http.Request, err error) {
	if errors.Is(err, context.Canceled) {
		return // Who asked left; nothing failed here.
	}
	kind, detail := account.FailureReason(err)
	key := r.Pattern + ": " + kind
	l.mu.Lock()
	defer l.mu.Unlock()
	if last, known := l.last[key]; known && time.Since(last) < failurePause {
		l.hidden[key]++
		return
	}
	if l.last == nil {
		l.last, l.hidden = map[string]time.Time{}, map[string]int{}
	}
	line := key
	if detail != "" {
		line += ": " + detail
	}
	if hidden := l.hidden[key]; hidden != 0 {
		line += fmt.Sprintf(" (%d more since the last line)", hidden)
	}
	log.Print(line)
	l.last[key], l.hidden[key] = time.Now(), 0
}

// unavailable is every 503 with a cause.
func (h *AccountHandler) unavailable(w http.ResponseWriter, r *http.Request, err error, code string) {
	h.failures.note(r, err)
	accountError(w, http.StatusServiceUnavailable, code)
}
