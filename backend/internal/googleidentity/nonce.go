package googleidentity

import (
	"crypto/sha256"
	"encoding/base64"
)

// nonceClaim is what Google must have signed for these 32 bytes. Only their one
// canonical text is accepted: no padding, line breaks or loose trailing bits.
func nonceClaim(nonce string) (string, bool) {
	raw, err := base64.RawURLEncoding.Strict().DecodeString(nonce)
	if err != nil || len(raw) != 32 || len(nonce) != 43 {
		return "", false
	}
	digest := sha256.Sum256(raw)
	return base64.RawURLEncoding.EncodeToString(digest[:]), true
}
