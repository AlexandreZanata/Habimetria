package googleidentity

import (
	"context"
	"errors"
	"net/http"
	"strings"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

const (
	tokenAge  = 10 * time.Minute
	tolerance = time.Minute
)

// Verifier checks ID tokens made for one client id. It is safe for concurrent use.
type Verifier struct {
	clientID string
	clock    func() time.Time
	keys     *keySet
	parser   *jwt.Parser
}

// New uses http.DefaultClient and time.Now where client or clock is nil.
func New(clientID string, client *http.Client, clock func() time.Time) (*Verifier, error) {
	return newVerifier(clientID, client, clock, googleKeys)
}

func newVerifier(clientID string, client *http.Client, clock func() time.Time, address string) (*Verifier, error) {
	if clientID == "" || strings.TrimSpace(clientID) != clientID {
		return nil, errors.New("google client id is missing or has spaces around it")
	}
	if client == nil {
		client = http.DefaultClient
	}
	if clock == nil {
		clock = time.Now
	}
	return &Verifier{
		clientID: clientID, clock: clock, keys: newKeySet(client, address, clock),
		parser: jwt.NewParser(
			jwt.WithValidMethods([]string{jwt.SigningMethodRS256.Alg()}), jwt.WithTimeFunc(clock),
			jwt.WithLeeway(tolerance), jwt.WithExpirationRequired(), jwt.WithIssuedAt()),
	}, nil
}

// Verify receives the nonce as the app sent it: the bytes, not their digest.
// The caller still has to refuse the second use of a NonceDigest.
func (v *Verifier) Verify(ctx context.Context, idToken, nonce string) (Identity, error) {
	expected, ok := nonceClaim(nonce)
	if !ok {
		return Identity{}, ErrRejected
	}
	var c claims
	_, err := v.parser.ParseWithClaims(idToken, &c, func(token *jwt.Token) (any, error) {
		kid, _ := token.Header["kid"].(string)
		if kid == "" {
			return nil, ErrRejected
		}
		return v.keys.find(ctx, kid)
	})
	if errors.Is(err, ErrUnavailable) {
		return Identity{}, err
	}
	if err != nil {
		return Identity{}, ErrRejected // The library's reason may quote the token.
	}
	return v.identity(c, expected)
}
