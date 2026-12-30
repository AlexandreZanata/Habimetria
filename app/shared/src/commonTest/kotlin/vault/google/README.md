# Google consent tests

[GoogleConsentTest.kt](GoogleConsentTest.kt) uses an in-memory credential and a
mock HTTPS engine to check scope separation, nonce and audience, PKCE, callback
rejection, provisional grants, failed queue writes, silent renewal, redirects,
owner checks during revocation and error handling.
Run `./gradlew :shared:jvmTest --tests 'vault.google.*'` from `app/`.
These tests do not exercise a real Google client, device Keychain or iOS browser.
