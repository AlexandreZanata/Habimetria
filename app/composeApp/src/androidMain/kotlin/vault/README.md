# Android app

- [HabimetriaApp.kt](HabimetriaApp.kt): the process: one `AppContainer` that
  survives rotation, the camera, the file picker and the Drive export, which
  the upload job uses without the interface.
- [MainActivity.kt](MainActivity.kt): the window only; lends launchers to the
  adapters below.

Adapters of the shared interface:

- [documents/AndroidDocuments.kt](documents/AndroidDocuments.kt): opens and
  shares one finished file at a time through `FileProvider`.
- [ui/ImageDecoder.kt](ui/ImageDecoder.kt): decodes a photo at screen size,
  upright.
- [ui/capture/AndroidPhotoCapture.kt](ui/capture/AndroidPhotoCapture.kt): the
  system camera writes the exact JPEG to private storage.
- [ui/capture/AndroidLocationAccess.kt](ui/capture/AndroidLocationAccess.kt):
  foreground location, asked with the first photo.
- [ui/files/AndroidFilePicker.kt](ui/files/AndroidFilePicker.kt): system
  document picker with a size limit.
- [ui/files/SharedFileUri.kt](ui/files/SharedFileUri.kt): addresses given to
  other apps, limited to the folders in `res/xml/filepaths.xml`.

Saving in the user's Google Drive, the platform half of `vault.drive`
([contract](../../../../../../docs/03-architecture/drive_export.md)). Its
permissions and service are in
[androidDrive/AndroidManifest.xml](../../../androidDrive/AndroidManifest.xml):

- [drive/GoogleServices.kt](drive/GoogleServices.kt): whether this phone has
  Google services; without them the feature is hidden.
- [drive/AndroidDriveAccess.kt](drive/AndroidDriveAccess.kt): permission and
  tokens through Google's `AuthorizationClient`.
- [drive/DriveConsentScreen.kt](drive/DriveConsentScreen.kt): opens Google's
  screen and gives the answer to who asked, also after a rotation.
- [drive/AuthorizationStatus.kt](drive/AuthorizationStatus.kt): Google's status
  codes in the words of the app; the only log, without account or token.
- [drive/TokenRevocation.kt](drive/TokenRevocation.kt): gives the permission
  back when the account e-mail is unknown.
- [drive/AndroidDriveSchedule.kt](drive/AndroidDriveSchedule.kt): asks the
  system for one upload job when there is a network that fits.
- [drive/DriveUploadJob.kt](drive/DriveUploadJob.kt): that job, one pass over
  the queue, also with the app closed.

Its [tests](../../../androidUnitTest/kotlin/vault/drive/README.md) run on the
computer.

Report drawing, from the platform-neutral plan in `:shared`
([contract](../../../../../../docs/05-mobile/local_pdf_contract.md)):

- [pdf/AndroidPlanRenderer.kt](pdf/AndroidPlanRenderer.kt): draws the plan.
- [pdf/AndroidPdfDrawing.kt](pdf/AndroidPdfDrawing.kt): shapes, photos and QR.
- [pdf/AndroidPdfFonts.kt](pdf/AndroidPdfFonts.kt): typefaces and measurement.
- [pdf/AndroidPdfBudget.kt](pdf/AndroidPdfBudget.kt): photo quality that keeps
  the file under the size limit.
