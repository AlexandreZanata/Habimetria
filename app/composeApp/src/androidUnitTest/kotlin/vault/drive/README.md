# Google Drive tests, Android half

They run on the computer, without a phone and without Google. Run
`./gradlew :composeApp:testDebugUnitTest` from `app`.

- [FakeAuthorization.kt](FakeAuthorization.kt): stands in for Google's
  `AuthorizationClient`.
- [AndroidDriveAccessTest.kt](AndroidDriveAccessTest.kt): every answer,
  failure and silence of Google in the words of the app.
- [DriveConsentScreenTest.kt](DriveConsentScreenTest.kt): who gets the answer
  of Google's screen when the Activity changes or ends.

Google's real screens, the upload job and the Keystore need a device.
