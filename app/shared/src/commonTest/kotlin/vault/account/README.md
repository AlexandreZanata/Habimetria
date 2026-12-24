# Shared native session tests

- `SessionFixture.kt`: test-only in-memory vault, clocks and HTTP fixtures. It
  answers `ping` itself; the handler of each test sees account requests only.
- `AccountEntryTest.kt`: entry with the Google proof, exact body, refusals, lost
  answer, replacement of an ended session and the label of the phone.
- `GoogleNonceTest.kt`: test vector shared with the server contract.
- `SessionRotationTest.kt`: serialized consume, ambiguous response, crash/pending
  recovery, persistence failures and response User/family scope.
- `OfflineSessionTest.kt`: a saved session without network, with the service down,
  past its time and at the limit of tries.
- `AccountDeletionTest.kt`: mark before asking, refusal, lost answer that deleted
  or did not, unknown result and records of earlier versions.
- `SessionTransportTest.kt`: HTTPS origin pinning, exact routes, conflict codes,
  redirect denial, cross-origin record preservation, bounded decoding and
  credential redaction.
- `SessionControlsTest.kt`: this phone in the list, durable local logout before
  network, unconfirmed remote revocation, scoped 401 cleanup and stale coordinator
  isolation.
- `AccountProfileTest.kt`: authenticated profile scope and revoked-session cleanup.

Run `:shared:jvmTest`. No production plaintext/JVM secret adapter is provided.
Platform storage and owner acceptance require separate native evidence.
