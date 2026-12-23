// Package transfer gives authorized whole-file requests the time they need.
package transfer

import (
	"errors"
	"log"
	"net/http"
	"time"
)

// Time is enough for the largest accepted original (100 MB) at 1 Mbit/s.
const Time = 15 * time.Minute

// Allow replaces the short server deadlines for one request that carries a
// whole file. Handlers call it after the route guard ran, so a caller without
// access stays under the short limits.
func Allow(w http.ResponseWriter) {
	deadline := time.Now().Add(Time)
	control := http.NewResponseController(w)
	err := errors.Join(control.SetReadDeadline(deadline), control.SetWriteDeadline(deadline))
	if err != nil && !errors.Is(err, http.ErrNotSupported) {
		log.Printf("extend file transfer deadline: %v", err)
	}
}
