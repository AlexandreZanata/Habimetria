# JVM side of `:shared`

Exists for fast tests on a computer; there is no desktop app.

- `kotlin/vault/local/`: software key
  ([JvmSealSigner](kotlin/vault/local/JvmSealSigner.kt)), image decoding
  ([JvmScaler](kotlin/vault/local/JvmScaler.kt),
  [JvmImageOrientation](kotlin/vault/local/JvmImageOrientation.kt),
  [JvmDisplayRotation](kotlin/vault/local/JvmDisplayRotation.kt)),
  [JvmCertificateValidity](kotlin/vault/local/JvmCertificateValidity.kt),
  [LocationTracker](kotlin/vault/local/LocationTracker.kt),
  [PdfDims](kotlin/vault/local/PdfDims.kt),
  [Platform](kotlin/vault/local/Platform.kt)
- `kotlin/vault/local/db/`:
  [LocalDatabaseBuilder](kotlin/vault/local/db/LocalDatabaseBuilder.kt)
- `kotlin/vault/api/`: [Engine](kotlin/vault/api/Engine.kt),
  [FilesDir](kotlin/vault/api/FilesDir.kt)
