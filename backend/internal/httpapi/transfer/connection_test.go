package transfer

import (
	"io"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

const (
	serverLimit = 150 * time.Millisecond
	transferFor = 4 * serverLimit
)

// Sends one byte per step for longer than the server limit.
type slowBody struct{ left int }

func (b *slowBody) Read(p []byte) (int, error) {
	if b.left == 0 {
		return 0, io.EOF
	}
	b.left--
	time.Sleep(transferFor / 8)
	p[0] = 'x'
	return 1, nil
}

func limited(t *testing.T, handler http.HandlerFunc) string {
	t.Helper()
	srv := httptest.NewUnstartedServer(handler)
	srv.Config.ReadTimeout, srv.Config.WriteTimeout = serverLimit, serverLimit
	srv.Start()
	t.Cleanup(srv.Close)
	return srv.URL
}

func TestSlowUploadOutlivesTheServerLimits(t *testing.T) {
	received := make(chan error, 1)
	url := limited(t, func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path == "/file" {
			Allow(w)
		}
		_, err := io.Copy(io.Discard, r.Body)
		received <- err
		_, _ = io.WriteString(w, "stored")
	})
	response, err := http.Post(url+"/file", "application/pdf", &slowBody{left: 8})
	if err != nil {
		t.Fatal(err)
	}
	defer response.Body.Close()
	answer, err := io.ReadAll(response.Body)
	if uploaded := <-received; uploaded != nil || err != nil || string(answer) != "stored" {
		t.Fatalf("slow upload was cut: body %v, answer %q %v", uploaded, answer, err)
	}
	if other, err := http.Post(url+"/other", "application/pdf", &slowBody{left: 8}); err == nil {
		_ = other.Body.Close()
	}
	if uploaded := <-received; uploaded == nil {
		t.Fatal("the short limit does not apply without Allow, so this test proves nothing")
	}
}

func TestSlowDownloadOutlivesTheServerLimits(t *testing.T) {
	const parts = 8
	url := limited(t, func(w http.ResponseWriter, r *http.Request) {
		Allow(w)
		for range parts {
			time.Sleep(transferFor / parts)
			// The read deadline would cancel the storage read through this.
			if r.Context().Err() != nil {
				return
			}
			_, _ = io.WriteString(w, "part")
			_ = http.NewResponseController(w).Flush()
		}
	})
	response, err := http.Get(url)
	if err != nil {
		t.Fatal(err)
	}
	defer response.Body.Close()
	if got, err := io.ReadAll(response.Body); err != nil || string(got) != strings.Repeat("part", parts) {
		t.Fatalf("slow download was cut: %q %v", got, err)
	}
}
