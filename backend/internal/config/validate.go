package config

import (
	"errors"
	"fmt"
	"net/url"
	"strings"
)

// devHMAC is the committed dev-only default. It must never sign
// manifests in a shared/beta environment.
const devHMAC = "dev-only-change-me"

const (
	LegacyOwned                = "owned"
	LegacyUnclaimedDevelopment = "unclaimed-development"
)

// Validate protects signing, stored data and the legacy ownership boundary
// independently of billing. Only local HTTP development may use the
// development key, exception and published credentials. An advertised public
// origin counts as production, so a misspelled APP_ENV opens nothing.
func (c Config) Validate() error {
	if c.Environment != "" && c.Environment != "development" && c.Environment != "production" {
		return errors.New("APP_ENV must be development or production")
	}
	if c.LegacyAPIMode != "" && c.LegacyAPIMode != LegacyOwned && c.LegacyAPIMode != LegacyUnclaimedDevelopment {
		return errors.New("LEGACY_API_MODE must be owned or unclaimed-development")
	}
	protected := c.Environment == "production"
	for name, origin := range map[string]string{"VERIFY_BASE_URL": c.VerifyBaseURL, "PANEL_ORIGIN": c.PanelOrigin} {
		if origin == "" {
			continue
		}
		u, err := url.Parse(origin)
		if err != nil || (u.Scheme != "http" && u.Scheme != "https") || u.Hostname() == "" || u.User != nil {
			return fmt.Errorf("%s must be an HTTP(S) URL without credentials", name)
		}
		protected = protected || u.Scheme == "https" || !localHost(u.Hostname())
	}
	// The account surface signs nothing, so it has no key to protect.
	if protected && c.APISurface != SurfaceAccount && (len(c.HMACKey) < 32 || c.HMACKey == devHMAC || strings.TrimSpace(c.HMACKey) == "") {
		return errors.New("HMAC_KEY must be a random key of at least 32 bytes for production or non-local/HTTPS origins")
	}
	if protected {
		if err := c.validateCredentials(); err != nil {
			return err
		}
	}
	if c.LegacyAPIMode == LegacyUnclaimedDevelopment &&
		(c.Environment != "development" || protected || c.VerifyBaseURL == "" || c.PanelOrigin != "") {
		return errors.New("unclaimed-development requires APP_ENV=development, a local HTTP VERIFY_BASE_URL and no PANEL_ORIGIN")
	}
	if err := c.validateSurface(); err != nil {
		return err
	}
	if err := c.AccountMail.Validate(c.Environment); err != nil {
		return err
	}
	return c.Commerce.Validate(c.Environment)
}
