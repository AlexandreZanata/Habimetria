# Google identity

Decides whether a Google ID token proves who is entering. It reads no database
and grants no access: the store refuses the second use of a token and opens the
session. Contract: [Google sign-in](../../../docs/03-architecture/google_sign_in.md).

- `identity.go`: the verified identity, redacted in logs, and the two errors.
  `ErrRejected` never tells who asks the reason; `ErrUnavailable` means nothing was decided.
- `rejection.go`: which rule refused a token, for the operator's log only. It never
  quotes the token.
- `verifier.go`: algorithm, signature and time rules of one client id.
- `claims.go`: issuer, audience, age, nonce, subject and e-mail rules, and the
  cleaning of e-mail and name.
- `nonce.go`: from the 32 bytes of the app to the text that Google signs.
- `key_set.go`: Google's keys in memory. One fetch at a time, shared by who waits
  and independent of who started it. An unknown key causes at most one per minute;
  with no valid key, a failure is tried again after five seconds.
- `key_fetch.go`: address, size and lifetime limits, and which keys count.

Tests use a local key server and generated keys, never Google. `fixture_test.go`
has the server, the clock and an accepted token; `verifier_test.go`,
`signature_test.go` and `nonce_test.go` change one rule at a time;
`key_set_test.go` covers rotation, sharing and a Google that is down;
`key_fetch_test.go` covers lifetimes, weak keys and bad answers.
Signatures and time claims use [golang-jwt](https://github.com/golang-jwt/jwt).
