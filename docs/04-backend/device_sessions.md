# Native Device Sessions

C12 extends [authentication](account_authentication.md) and
[recovery](account_recovery.md). It grants no subscription or sync enrollment.
Local work never reads credentials or requires a successful account operation.

## Authority and rotation

Optional `device` login metadata contains a random UUID installation claim,
platform android/ios and a user-facing label (1-80 characters). It is not hardware
attestation. Password login creates a User-scoped family, 15-minute API access
and a purpose-specific random 256-bit refresh secret. Only digests reach SQL.
Legacy C10 login without device metadata remains access-only; cookies are separate.

Families expire after 30 server days, without extending on rotation. At most
20 live device sessions per User and 8192 generations per family are technical
abuse bounds, never commercial quotas. Re-login on the same User/device revokes
the earlier family. List returns only the User's live sessions, never secrets.
Over the bound the password entry answers 409. The entry with Google ends the oldest
session instead, because who is entering cannot end one by hand.

Refresh locks User then family, checks current role/status, device binding and
server expiry, consumes the current digest and inserts the next pair atomically.
Each rotation invalidates earlier family access. Reuse of any spent digest
commits revocation of the entire family before returning `401 session_ended`. A second
concurrent consume can therefore invalidate the first response; clients serialize
refresh and never retry an ambiguous response with the old secret. Other devices
and Users retain their own authority. Expiry/rotation exhaustion also deny access.
Password reset and credential/role/status/email changes revoke every User family.
A renewal writes an access record and counts as use of an account with Google. Deleting
the account removes its families; a renewal that waited for the deletion is the
neutral 401. Signing out ends the family that asked, also when a renewal replaced its
access in the meantime.

Migration `0014_account_device_sessions.sql` stores device families, spent
refresh digests and a family link on API access. Current audience, User and family
are checked on every request. Revocation deletes family access immediately for
subsequent requests. Consumed digests remain until family expiry for replay
detection; bounded cleanup on entry and renewal, and the daily command, delete expired
families and cascade their digests.
Privacy inventory covers identifiers, labels and server activity times; no lawful
retention duration is invented. Rollback disables device issuance, retains current
schema/consumer for outstanding sessions and never converts refresh into cookies.

## Transport

POST `/api/v1/account/sessions` retains legacy email/password behavior, or accepts
`device:{id,platform,label}` and returns access_token, refresh_token, session_id,
user_id, token_type=Bearer, expires_in (at most 900, clipped to the family
deadline) and refresh_expires_at.
POST `/account/sessions/refresh` under the same base accepts
`{refresh_token,device_id}` with no cookie/Origin/Authorization. Existing source
authentication limits apply. GET `/account/sessions` and DELETE
`/account/sessions/{id}` require a current API bearer and scope to its User.
Current-access logout revokes the linked family; legacy access logout is retained.
Own already-revoked session deletion is idempotent; foreign/unknown IDs are 404.
JSON body/media/known-field bounds and no-store errors follow C10. Malformed metadata
is 400, technical session cap 409 and outages 503. A refresh that is unknown, or comes
from another device, is `401 authentication_required`. One whose family ended while the
account exists is `401 session_ended`: whoever has that secret held the session, so this
reveals nothing new.

## Native storage and interruption contract

The shared coordinator pins credentials to one API origin and User/family. Access
stays in memory, refresh and identity metadata use only platform-protected storage.
Before sending refresh it atomically persists a pending state without the old
secret. Lost response, crash or persistence failure then requires deliberate login;
the previous secret is never replayed automatically. Concurrent callers serialize.
Logout forgets local authority durably before network revocation and distinguishes
local logout from unconfirmed remote revocation. It never deletes local collection.

Android uses an app-private no-backup atomic encrypted file with a non-exportable
Android Keystore AES-GCM key. iOS uses non-synchronizing application Keychain
generic-password records with WhenUnlockedThisDeviceOnly accessibility. No
plaintext, preferences or file fallback is permitted. Locked/corrupt/unavailable
storage fails closed for connected work, while the local app remains usable.
The adapters are injected through AppContainer; screens arrive in C13.

Transport is lazy HTTPS, without cookies, redirect following or automatic retry;
the old LAN HTTP mirror configuration cannot carry account credentials. Explicit
loopback development opt-in is separate and disabled in native injection.
Only explicit account operations open protected storage. Access expiry uses a
monotonic in-memory deadline, not a device claim of server time. Stale client
instances cannot reuse cached access or erase another saved User/family.

Android storage syncs the encrypted record and parent directory before readback.
Android 15+ requires unlocked key use; earlier releases use a Keyguard precheck
and app credential-encrypted storage. Hardware backing is never presumed.
iOS Keychain updates/readback run off the main thread with no shared access
group or iCloud synchronization. A one-byte non-secret marker, excluded from
backup, prevents silently reusing Keychain credentials surviving uninstall:
missing marker purges the old record before acknowledgment; failed purge or
corrupt marker cannot expose authority. Losing a marker may require fresh login.
Explicit forget can recover corrupt credentials/marker, leaving originals intact.

Implementation/test index: [app](../../app/README.md). Linux Kotlin compilation
does not validate Apple Keychain runtime, entitlements, reinstall or backup/restore.

Security references: [Android Keystore](https://developer.android.com/privacy-and-security/keystore),
[Apple accessibility](https://developer.apple.com/documentation/security/ksecattraccessiblewhenunlockedthisdeviceonly),
[refresh replay detection](https://www.rfc-editor.org/rfc/rfc9700.html#section-4.14.2).
This is application session rotation, not a claim to implement an OAuth server.
Device/iOS runtime and owner release acceptance remain separately unverified.

## Backend file index

`service/account/device_tokens.go`, `device_sessions.go` and their README index
the service/tests. PostgreSQL `device_access.go`, `device_login.go`,
`device_rotation.go`, `device_controls.go` own locks/issuance/rotation/controls and
`account_authority.go` the session behind a request; existing access/password-reset
stores apply family revocation. HTTP `account_devices.go`,
`account_devices_integration_test.go`, `account_sign_out_integration_test.go` and
`account_ended_integration_test.go` bind/test the classified JSON surface.
`internal/privacy/device_fields.go` registers personal-data purposes.
