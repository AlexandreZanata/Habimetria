# iOS side of `:shared`

Compiled on Linux, never executed ([status](../../../../../iosApp/README.md)).

- `local/`: [IosSealSigner](local/IosSealSigner.kt) (Keychain key),
  [IosCertificateValidity](local/IosCertificateValidity.kt),
  [IosBlockingLock](local/IosBlockingLock.kt),
  [IosScaler](local/IosScaler.kt), [IosImageDecode](local/IosImageDecode.kt),
  [IosDisplayRotation](local/IosDisplayRotation.kt),
  [LocationTracker](local/LocationTracker.kt), [PdfDims](local/PdfDims.kt),
  [Platform](local/Platform.kt),
  [PersonalCertificateSigner](local/PersonalCertificateSigner.kt) (not offered)
- `local/db/`: [LocalDatabaseBuilder](local/db/LocalDatabaseBuilder.kt)
- `api/`: [Engine](api/Engine.kt), [FilesDir](api/FilesDir.kt)
- [account/](account/README.md): protected account storage
