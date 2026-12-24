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
- `DeletionServer.kt`: a server with one account, for the two tests below.
- `AccountDeletionTest.kt`: mark before asking, refusal, an access that ran out, a
  session ended meanwhile and records of earlier versions.
- `DeletionProofTest.kt`: what each answer to the renewal of a marked session means,
  lost answers and the wrong clock of a phone.
- `LockedPhoneTest.kt`: an answer that arrives while the phone is locked is saved
  when it opens.
- `SessionTransportTest.kt`: HTTPS origin pinning, exact routes, known codes of 401
  and 409, the clock of the server,
  redirect denial, cross-origin record preservation, bounded decoding and
  credential redaction.
- `SessionControlsTest.kt`: this phone in the list, also during a renewal, durable
  local logout before network, unconfirmed remote revocation, a session that had
  already ended, scoped 401 cleanup and stale coordinator isolation.
- `AccountProfileTest.kt`: authenticated profile scope, a refused access that is
  renewed and revoked-session cleanup.

Run `:shared:jvmTest`. No production plaintext/JVM secret adapter is provided.
Platform storage and owner acceptance require separate native evidence.
