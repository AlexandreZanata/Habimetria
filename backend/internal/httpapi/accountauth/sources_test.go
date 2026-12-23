package accountauth

import (
	"net/http"
	"net/http/httptest"
	"net/netip"
	"testing"
)

func sent(remote string, realIP ...string) *http.Request {
	r := httptest.NewRequest("POST", "http://localhost/", nil)
	r.RemoteAddr = remote
	r.Header.Set("X-Forwarded-For", "203.0.113.99")
	if len(realIP) > 0 {
		r.Header["X-Real-Ip"] = realIP
	}
	return r
}

func TestSourcesBelieveOnlyATrustedProxy(t *testing.T) {
	sources := NewSources([]netip.Prefix{
		netip.MustParsePrefix("127.0.0.1/32"), netip.MustParsePrefix("172.16.0.0/12"), netip.MustParsePrefix("fd00::/8"),
	})
	for name, test := range map[string]struct {
		request     *http.Request
		of, address string
	}{
		"proxy":                {sent("127.0.0.1:9000", "203.0.113.7"), "203.0.113.7", "203.0.113.7"},
		"proxy in a range":     {sent("172.18.0.1:9000", "203.0.113.7"), "203.0.113.7", "203.0.113.7"},
		"proxy, mapped peer":   {sent("[::ffff:127.0.0.1]:9000", "203.0.113.7"), "203.0.113.7", "203.0.113.7"},
		"proxy by IPv6":        {sent("[fd00::2]:9000", "203.0.113.7"), "203.0.113.7", "203.0.113.7"},
		"proxy, mapped client": {sent("127.0.0.1:9000", "::ffff:203.0.113.7"), "203.0.113.7", "203.0.113.7"},
		"proxy, IPv6 client":   {sent("127.0.0.1:9000", "2001:db8:1:2:3:4:5:6"), "2001:db8:1:2::", "2001:db8:1:2:3:4:5:6"},
		"other peer":           {sent("192.0.2.1:9000", "203.0.113.7"), "192.0.2.1", "192.0.2.1"},
		"beside the range":     {sent("127.0.0.2:9000", "203.0.113.7"), "127.0.0.2", "127.0.0.2"},
		"other IPv6 peer":      {sent("[2001:db8:1:2:3:4:5:6]:9000", "203.0.113.7"), "2001:db8:1:2::", "2001:db8:1:2:3:4:5:6"},
		"peer with a zone":     {sent("[fe80::1%eth0]:9000", "203.0.113.7"), "fe80::", "fe80::1"},
		"no header":            {sent("127.0.0.1:9000"), "127.0.0.1", "127.0.0.1"},
		"two headers":          {sent("127.0.0.1:9000", "203.0.113.7", "203.0.113.8"), "127.0.0.1", "127.0.0.1"},
		"two in one header":    {sent("127.0.0.1:9000", "203.0.113.7, 203.0.113.8"), "127.0.0.1", "127.0.0.1"},
		"empty header":         {sent("127.0.0.1:9000", ""), "127.0.0.1", "127.0.0.1"},
		"not an address":       {sent("127.0.0.1:9000", "unknown"), "127.0.0.1", "127.0.0.1"},
		"address with a port":  {sent("127.0.0.1:9000", "203.0.113.7:80"), "127.0.0.1", "127.0.0.1"},
		"address with a zone":  {sent("127.0.0.1:9000", "fe80::1%text"), "127.0.0.1", "127.0.0.1"},
		"unknown peer":         {sent("invalid", "203.0.113.7"), "", ""},
	} {
		if got := sources.Of(test.request); got != test.of {
			t.Errorf("%s: source %q, want %q", name, got, test.of)
		}
		if got := sources.Address(test.request); got != test.address {
			t.Errorf("%s: address %q, want %q", name, got, test.address)
		}
	}
}

func TestSourcesWithoutRangesTrustNoHeader(t *testing.T) {
	for _, sources := range []Sources{{}, NewSources(nil)} {
		if got := sources.Of(sent("127.0.0.1:9000", "203.0.113.7")); got != "127.0.0.1" {
			t.Errorf("header trusted without a range: %q", got)
		}
	}
}

func TestSourcesKeepTheirOwnRanges(t *testing.T) {
	ranges := []netip.Prefix{netip.MustParsePrefix("127.0.0.1/32")}
	sources := NewSources(ranges)
	ranges[0] = netip.MustParsePrefix("0.0.0.0/0")
	if got := sources.Of(sent("192.0.2.1:9000", "203.0.113.7")); got != "192.0.2.1" {
		t.Errorf("ranges changed after the start: %q", got)
	}
}

func TestSourceIgnoresTheProxyHeader(t *testing.T) {
	if got := Source(sent("127.0.0.1:9000", "203.0.113.7")); got != "127.0.0.1" {
		t.Errorf("panel source %q", got)
	}
	if got := Source(sent("[2001:db8:1:2:3:4:5:6]:9000")); got != "2001:db8:1:2:3:4:5:6" {
		t.Errorf("panel source %q", got)
	}
}
