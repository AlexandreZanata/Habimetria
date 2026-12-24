package main

import (
	"context"
	"net/http"
	"time"
)

// accountDeadline is shorter than the 15 seconds after which the app and the
// proxy give up. A database that stops answering then gives an honest 503, and
// the request leaves its connection and its locks.
var accountDeadline = 10 * time.Second

func withDeadline(next http.Handler, limit time.Duration) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		ctx, cancel := context.WithTimeout(r.Context(), limit)
		defer cancel()
		next.ServeHTTP(w, r.WithContext(ctx))
	})
}
