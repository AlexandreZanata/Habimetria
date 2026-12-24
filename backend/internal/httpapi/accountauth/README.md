# Native authentication inputs

`transport.go` rejects ambient browser/mixed credentials and resolves only the
actual connection peer for throttling. `transport_test.go` checks malformed
headers, cookies, origins, IPv6 and forged proxy inputs. It grants no authority:
the account service validates token digest, audience, expiry and current User.
See [authentication](../../../../docs/04-backend/account_authentication.md).

`sources.go` resolves the source behind a known proxy. `NewSources` receives the
address ranges of `TRUSTED_PROXY`; only from them one valid `X-Real-IP` counts.
`Of` is the source for the limits, with IPv6 reduced to its `/64`; `Address` is
the whole address, for the access records. `Source` keeps the peer only.
`sources_test.go` checks trusted, untrusted and malformed inputs. Contract:
[Google sign-in](../../../../docs/03-architecture/google_sign_in.md#surface-of-the-first-version).
