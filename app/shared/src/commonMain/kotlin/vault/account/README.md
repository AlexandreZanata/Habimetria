# Connected account session authority

Contracts: [Google sign-in](../../../../../../../docs/03-architecture/google_sign_in.md),
[account deletion](../../../../../../../docs/03-architecture/account_deletion.md) and
[device sessions](../../../../../../../docs/04-backend/device_sessions.md).

- `SessionModels.kt`: redacted, bounded credential/response metadata and errors.
- `SessionVault.kt`: durable platform compare-and-set/erase contract and codec.
- `AccountApi.kt`: lazy pinned HTTPS transport, bounded responses, no redirects,
  cookies or automatic retries; explicit loopback-only development opt-in. A 409
  is told apart by the known stable code of its answer.
- `AccountSessions.kt`: serialized entry/refresh, memory-only access and durable
  pending rotation before sending a refresh secret. It asks `ping` first, so the
  saved session survives a missing network. A refresh that was sent and lost
  requires a new entry; cancellation/crash cannot replay a persisted old secret.
  Its `SessionClock` must count the time the phone sleeps, so each platform gives one.
- `SessionControls.kt`: profile with its User scope, own devices/revocation and
  local-versus-remote logout. A refused access is renewed and the question repeated
  once; only a refused renewal ends the saved session.
- `AccountDeletion.kt`: deletion with a mark saved before asking, and what a refused
  [renewal](../../../../../../../docs/03-architecture/account_deletion.md#in-the-app)
  says about the account. No other route is believed while the mark is set.
- `GoogleEntry.kt`: port to Google's screen and its possible answers.
  Android uses Credential Manager. [iOS](../google/README.md) uses the system browser.
- `GoogleNonce.kt`: the random bytes of one entry, as our server and Google get them.
- `DeviceIdentity.kt`: random non-secret id of the phone, reused by later entries,
  and the cleaning of its label.
- `SessionInstallation.kt`: non-secret installation marker; prevents silently
  reusing Keychain credentials surviving uninstall. Never stores credentials.

## One instance per process

`AccountSessions` serializes its operations, so the screen, the rows and the full
erase share one. `GoogleEntry.ask` runs before `enter`, outside that lock. `close`
is not for a screen that leaves. The full erase calls `forget` and
`DeviceIdentity.erase`; leaving or deleting the account keeps the id.

## Failure codes

| Code | Meaning | Saved session |
|---|---|---|
| `network_unavailable` | No answer. At the entry, a new proof is needed | Kept |
| `service_unavailable` | The service answered that it is down | Kept |
| `too_many_attempts` | Limit of tries; wait | Kept |
| `sign_in_required` | The session is over: its time passed, or a refresh was lost or refused, also for a reason this version does not know | Erased. Kept when its time passed or the app died halfway; `enter` replaces it |
| `authentication_required` | At `enter`, the server refused the proof. Elsewhere, no session is saved | None |
| `email_in_use` | Entry: the e-mail belongs to another account | None is opened |
| `session_limit` | Entry: too many phones | None is opened |
| `already_connected` | Entry: a session is already saved | Kept |
| `hosted_data` | Deletion refused: the User owns hosted Properties | Kept |
| `deletion_unknown` | A deletion was asked and nothing proves the result | Kept, marked |
| `account_deleted` | The deletion asked before did happen | Erased |
| `account_not_deleted` | It did not happen, and the session is over | Erased |
| `deletion_unprovable` | The session is over and nobody can tell any more | Erased |
| `origin_mismatch` | The saved session belongs to another service | Kept until `forget` |
| `session_changed` | Another instance changed the record; try again | As the other left it |
| `storage_locked`, `storage_unavailable` | The phone cannot open its storage now, or at all | Kept until `forget` |
| `insecure_origin`, `invalid_request`, `invalid_response`, `not_found` | Wrong build value, refused input, unusable answer, unknown phone | Kept |

While the mark is set, any failure of the server or network is `deletion_unknown`. It
stays so if the secret is lost. Past the time of the session the server is still asked,
because the clock of the phone may be wrong. When a renewal works, the mark goes away
and `takeDeletionDenial` says once that the deletion did not happen.

`LogoutResult.remoteRevoked` is false only when this phone may still be in the list of
the server: a session that had already ended counts as told.

No local database/collection/queue is read or deleted. Production has no
JVM/file/preference secret fallback. Platform implementations live under
androidMain/iosMain `vault/account`; tests use commonTest doubles only.
