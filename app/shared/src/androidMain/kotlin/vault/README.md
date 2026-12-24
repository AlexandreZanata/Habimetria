# Android side of `:shared`

- `local/`: [AndroidSealSigner](local/AndroidSealSigner.kt) (Keystore key),
  [AndroidCertificateValidity](local/AndroidCertificateValidity.kt),
  [AndroidScaler](local/AndroidScaler.kt),
  [AndroidImageDecode](local/AndroidImageDecode.kt),
  [AndroidDisplayRotation](local/AndroidDisplayRotation.kt),
  [LocationTracker](local/LocationTracker.kt) (cached fix, foreground only),
  [PdfDims](local/PdfDims.kt), [Platform](local/Platform.kt)
- `local/db/`: [LocalDatabaseBuilder](local/db/LocalDatabaseBuilder.kt)
- `api/`: [Engine](api/Engine.kt), [FilesDir](api/FilesDir.kt)
- [account/](account/README.md): protected account storage

Code shared with the JVM is in
[jvmAndAndroidMain](../../../jvmAndAndroidMain/README.md); the iOS and JVM
counterparts have the same names in `iosMain` and `jvmMain`.
