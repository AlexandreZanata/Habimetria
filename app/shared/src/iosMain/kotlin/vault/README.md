# iOS side of `:shared`

Compiled on Linux, runtime checks require Apple platforms ([status](../../../../../iosApp/README.md)).

- `local/`: [IosSealSigner](local/IosSealSigner.kt) (Keychain key),
  [IosSecurity](local/IosSecurity.kt) (Core Foundation data and attributes),
  [IosCertificateValidity](local/IosCertificateValidity.kt),
  [IosBlockingLock](local/IosBlockingLock.kt),
  [IosScaler](local/IosScaler.kt), [IosImageDecode](local/IosImageDecode.kt),
  [IosDisplayRotation](local/IosDisplayRotation.kt),
  [LocationTracker](local/LocationTracker.kt), [PdfDims](local/PdfDims.kt),
  [Platform](local/Platform.kt),
  [PersonalCertificateSigner](local/PersonalCertificateSigner.kt) (A1 import and declaration signature),
  [IosCertificateChain](local/IosCertificateChain.kt) (offline signature checks)
- `local/db/`: [LocalDatabaseBuilder](local/db/LocalDatabaseBuilder.kt)
- `api/`: [Engine](api/Engine.kt), [FilesDir](api/FilesDir.kt)
- [IosDriveExport](drive/IosDriveExport.kt) enforces the saved network
  preference on URLSession requests.
- [account/](account/README.md): protected account storage
