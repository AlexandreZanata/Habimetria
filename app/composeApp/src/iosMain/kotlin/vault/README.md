# iOS adapters

The [Swift host](../../../../../iosApp/README.md) owns the UIKit screens.
Kotlin compilation on Linux does not establish device behavior.

- [MainViewController.kt](MainViewController.kt): entry point and wiring.
- [Google consent](google/README.md) wires the optional account and Drive.
- [drive/IosDriveJobs.kt](drive/IosDriveJobs.kt) bridges the queue to
  [background processing](../../../../../iosApp/Background/README.md).
- [ui/ImageDecoder.kt](ui/ImageDecoder.kt): decodes a photo at screen size.
- [ui/files/IosFilePicker.kt](ui/files/IosFilePicker.kt) receives bounded
  private copies from [SwiftFiles](../../../../../iosApp/SwiftFiles.swift).
- [ui/capture/IosPhotoCapture.kt](ui/capture/IosPhotoCapture.kt) connects
  the shared pending capture to [SwiftCamera](../../../../../iosApp/SwiftCamera.swift),
  [CameraViewController](../../../../../iosApp/CameraViewController.swift)
  and [CameraSession](../../../../../iosApp/CameraSession.swift).
- [ui/capture/IosLocationAccess.kt](ui/capture/IosLocationAccess.kt)
  delegates the first-photo permission and warmup to Core Location.
- [pdf/IosPlanRenderer.kt](pdf/IosPlanRenderer.kt),
  [pdf/IosPdfText.kt](pdf/IosPdfText.kt) and
  [pdf/IosPdfImages.kt](pdf/IosPdfImages.kt) draw the shared Report plan
  with Android's [photo budget](../../../commonMain/kotlin/vault/pdf/PdfPhotoBudget.kt).

[IosCaptureBridgeTest](../../../iosTest/kotlin/vault/ui/IosCaptureBridgeTest.kt)
checks pending JPEG preservation, native replies, file limits and cleanup.
It uses temporary files and requires no camera or Photos permission.
