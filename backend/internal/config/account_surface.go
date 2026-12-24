package config

import (
	"errors"
	"net"
	"net/netip"
	"regexp"
	"strings"

	"github.com/jackc/pgx/v5/pgconn"
)

const (
	SurfaceFull    = "full"
	SurfaceAccount = "account"
)

// The id is public. Its form keeps out what is not: a client secret pasted here
// would be compared with every token and never match.
var googleClientID = regexp.MustCompile(`^[0-9]+(-[a-z0-9_]+)?\.apps\.googleusercontent\.com$`)

// TrustedProxies reads TRUSTED_PROXY: comma-separated address ranges of the
// peers whose X-Real-IP is believed.
func (c Config) TrustedProxies() ([]netip.Prefix, error) {
	var ranges []netip.Prefix
	if strings.TrimSpace(c.TrustedProxy) == "" {
		return ranges, nil
	}
	for value := range strings.SplitSeq(c.TrustedProxy, ",") {
		prefix, err := netip.ParsePrefix(strings.TrimSpace(value))
		// A range of every address would let each client choose its own source.
		if err != nil || prefix.Bits() == 0 {
			return nil, errors.New("TRUSTED_PROXY must list address ranges such as 127.0.0.1/32, never all addresses")
		}
		ranges = append(ranges, prefix.Masked())
	}
	return ranges, nil
}

func (c Config) validateSurface() error {
	if c.APISurface != "" && c.APISurface != SurfaceFull && c.APISurface != SurfaceAccount {
		return errors.New("API_SURFACE must be full or account")
	}
	if _, err := c.TrustedProxies(); err != nil {
		return err
	}
	if c.GoogleClientID != "" && !googleClientID.MatchString(c.GoogleClientID) {
		return errors.New("GOOGLE_SIGN_IN_CLIENT_ID must be the id of a Web client, ending in .apps.googleusercontent.com")
	}
	if c.APISurface != SurfaceAccount {
		return nil
	}
	if c.GoogleClientID == "" {
		return errors.New("API_SURFACE=account requires GOOGLE_SIGN_IN_CLIENT_ID")
	}
	mail := c.AccountMail
	mail.Mode = "" // Always has a default, so it says nothing about intent.
	if c.PanelOrigin != "" || (mail != AccountMailConfig{} && mail != AccountMailConfig{Enabled: "false"}) {
		return errors.New("API_SURFACE=account has no panel or mail: unset PANEL_ORIGIN and ACCOUNT_MAIL_*")
	}
	// No origin says that this surface is public, so a forgotten APP_ENV shows
	// only here: the development password is for a database on this machine.
	if database, err := pgconn.ParseConfig(c.DatabaseURL); err != nil || !localHost(database.Host) {
		return c.validateCredentials()
	}
	return nil
}

func localHost(host string) bool {
	ip := net.ParseIP(host)
	return strings.EqualFold(host, "localhost") || strings.HasPrefix(host, "/") || (ip != nil && ip.IsLoopback())
}
