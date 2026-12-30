# iOS Google consent

- [IosGoogle.kt](IosGoogle.kt) wires the optional account and Google Drive
  into the shared container, including cleanup on a full erase.
- [GoogleBrowser.kt](GoogleBrowser.kt) opens the iOS authentication sheet only
  when asked, uses the active window and cancels with its caller. It requests a
  private session to keep the two account choices independent.

See [Google setup](../../../../../../../store/google_drive_setup.md)
and the [OAuth contract](../../../../../../shared/src/commonMain/kotlin/vault/google/README.md).
