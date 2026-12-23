# iOS adapters

Compiled on Linux, never executed: there is no Xcode project yet. Status and
steps are in [iosApp](../../../../../iosApp/README.md).

- [MainViewController.kt](MainViewController.kt): entry point and wiring.
- [ui/ImageDecoder.kt](ui/ImageDecoder.kt): decodes a photo at screen size.
- [ui/files/IosFilePicker.kt](ui/files/IosFilePicker.kt): system document
  picker with a size limit.
- [ui/capture/IosPhotoCapture.kt](ui/capture/IosPhotoCapture.kt) and
  [ui/capture/IosCameraSession.kt](ui/capture/IosCameraSession.kt): capture
  without a viewfinder, which must exist before any release.
- [pdf/IosPlanRenderer.kt](pdf/IosPlanRenderer.kt),
  [pdf/IosPdfText.kt](pdf/IosPdfText.kt) and
  [pdf/IosPdfImages.kt](pdf/IosPdfImages.kt): draw the shared Report plan.
