# Google Sign-In

How a Google Account becomes a User. Behavior:
[optional account](../02-product/optional_account.md). Extends the
[identity lifecycle](account_lifecycle.md) and the
[device sessions](../04-backend/device_sessions.md).
Erasing: [account deletion](account_deletion.md).

## Flow

1. The app makes 32 random bytes and asks for a Google ID token through
   Android's Credential Manager or the iOS system authentication sheet, giving
   Google the digest of those bytes. Only basic identity scopes are requested.
   The account never uses Google access tokens or requests Drive permission.
2. The app sends the ID token, the bytes and the device metadata to the server,
   once. The token is never stored or logged on either side. A lost answer means
   starting again from step 1.
3. The server checks the token, finds or creates the User and opens a device
   session in the same transaction.

Encoding is always base64url without padding, 43 characters: `nonce` in the
request is the 32 bytes; the value given to Google is SHA-256 over the 32 bytes,
not over their text. Test vector, bytes `00` to `1f`:

    nonce  AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8
    Google Yw3NKWbEM2aRElRIu7JbT_QSpJxzLbLIq8G4WBvXEN0

## Server check

A token is accepted only when all of these hold; anything else is the neutral
`401 authentication_required`, and the rule that failed goes only to the operator's log:

- signed with `RS256` by a key Google publishes now. No other algorithm;
- `iss` is `https://accounts.google.com` or `accounts.google.com`;
- `aud` is exactly the configured web client id, one value;
- `exp` is in the future and `iat` is at most ten minutes old, with one minute of
  tolerance. The server clock decides;
- the `nonce` claim is the digest of the bytes sent, compared in constant time;
- it was never used before. The digest of the claim is kept until the token could
  no longer be accepted, and a second use is refused;
- `sub` has 1 to 255 ASCII characters, `email` is a valid address and
  `email_verified` is true.

Google's keys stay in memory for as long as its `Cache-Control` says, between
five minutes and one day. An unknown `kid` causes at most one new fetch per
minute, and concurrent requests share it. When Google cannot be reached and no
valid key is in memory, the answer is `503`, never acceptance.

## Identity

`sub` is the identity, compared as exact text. The e-mail is contact data,
because it can change hands: a new `sub` never enters an existing User by e-mail.

1. Lock the `users` table and the User of that `sub`, in the order of the other
   stores. The User must be active, ordinary and not deleted, or the answer is the
   neutral `401`. Nothing is written before this check.
2. Without that `sub`, create a User with the e-mail and the identity. Two first
   entries at the same time create one User and both succeed.
3. If the e-mail belongs to another User, answer `409 email_in_use`. The person
   just proved to Google that the address is theirs, so this reveals little.
4. For a known User refresh name and e-mail first. A missing name keeps the former
   one; an e-mail of another User keeps the former one, and is looked for first,
   because PostgreSQL logs the value of a write it refuses. A changed e-mail ends the
   sessions of the other phones, by the existing rule.
5. Only then open the device session. Over the technical limit, the oldest session
   ends: who is entering cannot end one by hand.

Google's picture is not read. A User created here has no password and is
`panel_managed = false`, so registration, recovery, verification and activation
links do not reach it. `panel-owner` refuses its e-mail and staff cannot give it a
staff role: no staff action enters as it or turns it into another kind of User.

The session rules accept a User that has a password **or** a Google identity. The
rules of the password entry stay as they are and never match an absent password.

## API

| Method and path | Class | Body and answer |
|---|---|---|
| POST `/api/v1/account/sessions/google` | public_control | `{id_token, nonce, device}`; the answer of the password entry with a device; `409 email_in_use` |
| DELETE `/api/v1/account` | account_control | `204`; `409 hosted_data` while the User owns hosted Properties; `401 session_ended` when the session ended while the request waited |

Transport rules, throttling and other errors are those of the account routes. A
renewal answers `401 session_ended` when the account still exists and only the session
ended, which the app needs after [asking for a deletion](account_deletion.md).

## Surface of the first version

`API_SURFACE=account` binds only `healthz`, `readyz`, `ping`, Google sign-in,
refresh, profile, devices, sign-out and deletion. The panel, passwords, mail,
storage and every hosted route do not exist there, so an account cannot send files
to a service that is not offered yet. It requires the Google client id, needs no
object storage and refuses panel and mail settings. `full`, the default, is for
development.

`TRUSTED_PROXY` names the peers, by address range, whose single valid `X-Real-IP`
is the source of a request. From any other peer the header is ignored. The proxy
overwrites it with the address it verified, never with one sent by the client. An
IPv6 source counts by its `/64`.

## iOS

- [The system browser](../../app/composeApp/src/iosMain/kotlin/vault/google/README.md)
  opens only on a tap. Each interaction requests an ephemeral session and a fresh
  account selection. The app keeps no Google account choice to forget on logout.
- The [authorization request](../../app/shared/src/commonMain/kotlin/vault/google/README.md)
  uses a random state, PKCE S256 and the reversed iOS client scheme. The
  [Web client audience](https://developers.google.com/identity/sign-in/ios/reference/Classes/GIDConfiguration)
  is sent in both the authorization and code exchange requests. A wrong audience
  or nonce stops the entry locally. All server checks above still apply.
- Only the Habimetria session is saved for this account, in a device-only
  Keychain item accessible while unlocked. The independent Google Drive grant
  can belong to a different person and survives an account logout or deletion.

## Android

- The Google button uses `GetSignInWithGoogleOption`, alone in its request.
- The entry runs in the scope of the process, so rotating the phone neither
  cancels it nor loses its answer.
- `Sair da conta`, `Excluir conta` and the full erase also call
  `clearCredentialState`. They never call `revokeAccess`: Google would end the Drive
  permission of the same account too.

## Both platforms

- Before spending the refresh secret the app asks `ping`, which answers `200` only
  while the database answers too. With anything else the saved session stays untouched:
  the screen says there is no internet when nothing answered, and that the service did
  not answer as it should when something else came back.
- The device id is random, kept in a file outside the backup and erased with the
  data of the phone. The label is the maker and model of the phone.
- Origin and Google client id are build values, public by nature. Neither the app
  nor the server has a Google client secret.
