# Optional account tests, Android half

They run on the computer, without a phone and without Google. Run
`./gradlew :composeApp:testDebugUnitTest` from `app`.

- [FakeCredentials.kt](FakeCredentials.kt): stands in for Android's
  Credential Manager.
- [AndroidGoogleEntryTest.kt](AndroidGoogleEntryTest.kt): what Google is asked
  and what each of its answers, failures and silences becomes.
- [GoogleSignInScreenTest.kt](GoogleSignInScreenTest.kt): over which Activity
  Google's screen opens when it changes or ends.
- [GoogleProblemsTest.kt](GoogleProblemsTest.kt): every failure in the words of
  the app, and leaving without Google's help.
- [PhoneLabelTest.kt](PhoneLabelTest.kt): the name of this phone in the list.

Google's real screen, the Keystore and the server need a device.
