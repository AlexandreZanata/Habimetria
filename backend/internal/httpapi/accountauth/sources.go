package accountauth

import (
	"net/http"
	"net/netip"
	"slices"
)

// Sources names who sent a request that may come through a known proxy.
// Without address ranges it trusts only the connection peer, as Source does.
type Sources struct{ trusted []netip.Prefix }

func NewSources(trusted []netip.Prefix) Sources {
	return Sources{slices.Clone(trusted)}
}

// Of is the source that limits count. A person with IPv6 holds a whole /64, so
// all of it is one source, written as its first address.
func (s Sources) Of(r *http.Request) string {
	ip := s.client(r)
	if ip.Is6() {
		ip = netip.PrefixFrom(ip, 64).Masked().Addr()
	}
	return text(ip)
}

// Address is the whole address, for the access records.
func (s Sources) Address(r *http.Request) string {
	return text(s.client(r).WithZone(""))
}

// client believes X-Real-IP only when a trusted peer sent exactly one address.
func (s Sources) client(r *http.Request) netip.Addr {
	direct := peer(r)
	values := r.Header.Values("X-Real-IP")
	if len(values) != 1 || !slices.ContainsFunc(s.trusted, func(p netip.Prefix) bool { return p.Contains(direct) }) {
		return direct
	}
	ip, err := netip.ParseAddr(values[0])
	if err != nil || ip.Zone() != "" {
		return direct
	}
	return ip.Unmap()
}
