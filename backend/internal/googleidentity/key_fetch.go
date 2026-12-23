package googleidentity

import (
	"context"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"math/big"
	"net/http"
	"strconv"
	"strings"
	"time"
)

const (
	googleKeys  = "https://www.googleapis.com/oauth2/v3/certs"
	maxKeyBody  = 64 << 10
	minLifetime = 5 * time.Minute
	maxLifetime = 24 * time.Hour
)

func (s *keySet) fetch(ctx context.Context) (map[string]*rsa.PublicKey, time.Duration, error) {
	request, err := http.NewRequestWithContext(ctx, http.MethodGet, s.address, nil)
	if err != nil {
		return nil, 0, fmt.Errorf("build key request: %w", err)
	}
	response, err := s.client.Do(request)
	if err != nil {
		return nil, 0, fmt.Errorf("fetch keys: %w", err)
	}
	defer response.Body.Close()
	if response.StatusCode != http.StatusOK {
		return nil, 0, fmt.Errorf("fetch keys: status %d", response.StatusCode)
	}
	body, err := io.ReadAll(http.MaxBytesReader(nil, response.Body, maxKeyBody))
	if err != nil {
		return nil, 0, fmt.Errorf("read keys: %w", err)
	}
	keys, err := parseKeys(body)
	return keys, lifetime(response.Header), err
}

// lifetime is the max-age of Cache-Control between the two limits.
func lifetime(header http.Header) time.Duration {
	for directive := range strings.SplitSeq(strings.Join(header.Values("Cache-Control"), ","), ",") {
		name, value, _ := strings.Cut(strings.TrimSpace(directive), "=")
		if !strings.EqualFold(name, "max-age") {
			continue
		}
		seconds, err := strconv.ParseInt(strings.Trim(value, `"`), 10, 64)
		if err != nil && !errors.Is(err, strconv.ErrRange) {
			return minLifetime
		}
		// Compared in seconds, because a large value does not fit a Duration.
		seconds = max(int64(minLifetime/time.Second), min(seconds, int64(maxLifetime/time.Second)))
		return time.Duration(seconds) * time.Second
	}
	return minLifetime
}

type publishedKey struct {
	Type     string `json:"kty"`
	Use      string `json:"use"`
	Alg      string `json:"alg"`
	ID       string `json:"kid"`
	Modulus  string `json:"n"`
	Exponent string `json:"e"`
}

// parseKeys leaves out keys of other kinds, which Google may publish some day.
func parseKeys(body []byte) (map[string]*rsa.PublicKey, error) {
	var document struct {
		Keys []publishedKey `json:"keys"`
	}
	if err := json.Unmarshal(body, &document); err != nil {
		return nil, fmt.Errorf("decode keys: %w", err)
	}
	keys := make(map[string]*rsa.PublicKey, len(document.Keys))
	for _, published := range document.Keys {
		if key := published.rsa(); key != nil {
			keys[published.ID] = key
		}
	}
	if len(keys) == 0 {
		return nil, errors.New("decode keys: no usable key")
	}
	return keys, nil
}

// rsa returns nil unless the key signs with RS256 and has at least 2048 bits.
func (k publishedKey) rsa() *rsa.PublicKey {
	if k.Type != "RSA" || k.Use != "sig" || (k.Alg != "" && k.Alg != "RS256") || k.ID == "" {
		return nil
	}
	n, modulusErr := base64.RawURLEncoding.DecodeString(k.Modulus)
	e, exponentErr := base64.RawURLEncoding.DecodeString(k.Exponent)
	if modulusErr != nil || exponentErr != nil {
		return nil
	}
	modulus, exponent := new(big.Int).SetBytes(n), new(big.Int).SetBytes(e)
	if modulus.BitLen() < 2048 || exponent.BitLen() > 31 {
		return nil // crypto/rsa itself refuses exponents under 2.
	}
	return &rsa.PublicKey{N: modulus, E: int(exponent.Int64())}
}
