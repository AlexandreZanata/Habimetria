package googleidentity

import (
	"crypto/sha256"
	"crypto/subtle"
	"net/mail"
	"strings"
	"unicode"

	"github.com/golang-jwt/jwt/v5"
)

// claims has strict types: "true" as text does not verify an e-mail.
type claims struct {
	jwt.RegisteredClaims
	Nonce         string `json:"nonce"`
	Email         string `json:"email"`
	EmailVerified bool   `json:"email_verified"`
	Name          string `json:"name"`
}

// identity applies the rules left after the signature, exp and a future iat.
func (v *Verifier) identity(c claims, nonce string) (Identity, error) {
	if c.IssuedAt == nil {
		return Identity{}, rejection("no issue time")
	}
	usableUntil := c.IssuedAt.Add(tokenAge + tolerance)
	email, validEmail := cleanEmail(c.Email)
	switch {
	case !v.clock().Before(usableUntil):
		return Identity{}, rejection("too old")
	case c.Issuer != "https://accounts.google.com" && c.Issuer != "accounts.google.com":
		return Identity{}, rejection("issuer")
	case len(c.Audience) != 1 || c.Audience[0] != v.clientID:
		return Identity{}, rejection("audience, which is not the configured client id")
	case subtle.ConstantTimeCompare([]byte(c.Nonce), []byte(nonce)) != 1:
		return Identity{}, rejection("nonce")
	case !validSubject(c.Subject) || !validEmail || !c.EmailVerified:
		return Identity{}, rejection("subject or e-mail")
	}
	return Identity{
		Subject: c.Subject, Email: email, Name: cleanName(c.Name),
		NonceDigest: sha256.Sum256([]byte(c.Nonce)), UsableUntil: usableUntil,
	}, nil
}

// validSubject also refuses control characters, which Google never uses and
// PostgreSQL text does not hold in full.
func validSubject(subject string) bool {
	for _, r := range subject {
		if r < ' ' || r > '~' {
			return false
		}
	}
	return len(subject) >= 1 && len(subject) <= 255
}

// cleanEmail follows the same rules as the addresses of the other account routes.
func cleanEmail(email string) (string, bool) {
	email = strings.ToLower(strings.TrimSpace(email))
	address, err := mail.ParseAddress(email)
	if err != nil || address.Address != email || len(email) > 254 || strings.ContainsAny(email, "\r\n") {
		return "", false
	}
	for _, r := range email {
		if r > unicode.MaxASCII {
			return "", false
		}
	}
	return email, true
}

func cleanName(name string) string {
	name = strings.TrimSpace(strings.Map(func(r rune) rune {
		if unicode.IsControl(r) {
			return -1
		}
		return r
	}, name))
	if runes := []rune(name); len(runes) > 100 {
		name = strings.TrimSpace(string(runes[:100]))
	}
	return name
}
