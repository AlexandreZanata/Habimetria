# Google consent in the system browser

The [iOS adapter](../../../../iosMain/kotlin/vault/account/README.md) supplies
the browser, entropy, Darwin HTTP engine and Keychain. Android keeps using
Credential Manager and Google Identity Services.

- [GoogleAuthorization.kt](GoogleAuthorization.kt) binds one code to one app
  redirect, state, PKCE verifier and purpose. Only the account requests a
  nonce and the Web client audience.
- [GoogleOAuth.kt](GoogleOAuth.kt) exchanges, renews and revokes at fixed HTTPS
  endpoints. The server verifies every ID token and makes the session decision.
- [GoogleDriveAccess.kt](GoogleDriveAccess.kt) renews silently. Only a user tap
  may open consent. The shared [Drive queue](../drive/README.md) checks the
  account of each new access token before use.

[Protocol tests](../../../../commonTest/kotlin/vault/google/README.md)
exercise both flows without contacting Google.
