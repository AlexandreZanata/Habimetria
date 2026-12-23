# Android app

- [HabimetriaApp.kt](HabimetriaApp.kt): the process: one `AppContainer` that
  survives rotation, the camera and the file picker.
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

Report drawing, from the platform-neutral plan in `:shared`
([contract](../../../../../../docs/05-mobile/local_pdf_contract.md)):

- [pdf/AndroidPlanRenderer.kt](pdf/AndroidPlanRenderer.kt): draws the plan.
- [pdf/AndroidPdfDrawing.kt](pdf/AndroidPdfDrawing.kt): shapes, photos and QR.
- [pdf/AndroidPdfFonts.kt](pdf/AndroidPdfFonts.kt): typefaces and measurement.
- [pdf/AndroidPdfBudget.kt](pdf/AndroidPdfBudget.kt): photo quality that keeps
  the file under the size limit.
