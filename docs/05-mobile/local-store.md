# Local Store — SQLite Schema and Files (L1/L4/L5)

Normative for the on-device core. Code: `vault.local.db` in `:shared`.

## Database

- Room KMP, `VaultDatabase`, schema v19, entities:
  `properties → inspections → rooms → evidences → findings`
  with optional `tenancies` and `inspection_report_details`
  plus `manifests` (unique per inspection).
- `properties.archived` (v14, U07): active vs archived visibility.
  Organizational only, never in Manifest payloads; legacy rows migrate
  as active. Empty unlinked Properties delete, populated ones archive.
- `properties.photoPath` (v19): optional cover photo for the home card.
  Organizational only, never in Manifest payloads; legacy rows migrate
  with null (placeholder art).
- Schema JSON exports to `app/shared/schemas/` and is committed.
  Version bumps require explicit `Migration` SQL; destructive
  migration is forbidden (photos must survive upgrades).
- v1 capture core → v2 location/EXIF columns → v3 manifests →
  v4 reports with detached receipts.
- Device time and GPS stay device claims. No `received_at_server`,
  no certified `sealed_at` columns exist locally.

## Schema v16

- Optional Inspection.tenancyId; direct propertyId is backfilled from every
  legacy Tenancy. IDs, signed Manifest bytes and original files survive.
- Report.versionNumber preserves artifact history; manifestId is no longer
  unique in reports. READY bytes are never regenerated in place.
- Evidence adds nullable mockSignal, fixTimeDevice, deviceUtcOffsetMinutes
  and exifOrientation. Legacy simulation status stays unknown.
- Draft writes and sealing share a process-wide lock. LocalSealer builds
  canonical v3 data from the locked snapshot, including report details
  finding labels, responsibility attachment digests and encoded/display
  dimensions. Direct DAO access is reserved for storage internals.

## Seal (L5)

- Eligibility shows rooms/evidence/findings, per-room coverage gaps
  and unreadable originals. Gaps display honestly without blocking;
  empty inspections and unreadable originals block with reason codes.
- `LocalSealer` validates originals (hash recompute), freezes the
  canonical Manifest, signs with the installation key and commits
  manifest + terminal SEALED in one `@Transaction`. Retries and
  double taps return the same snapshot (identity = manifest hash).
- Signatures: ECDSA P-256/SHA-256, raw 64-byte R||S wire format,
  uncompressed 65-byte public keys, keyId = SHA-256 hex. Keystore /
  Secure Enclave when present, labeled software keys otherwise.
  On iOS a random lookup tag in the backup-excluded app root links the
  Keychain item to this installation. Erasing Inspections keeps that key.
  A fresh install has no tag and starts with a different key. Earlier
  installations with retained public keys continue to use their old tag.
- `sealedAtDevice` is a device claim. Post-seal changes use
  Occurrence/Addendum (later phase), never reopening.

## Files

- Originals: `<filesDir>/vault/originals/<evidenceId>.bin`, written to
  `.tmp` then atomically renamed. Name never derives from photo counts.
- Property covers: `vault/property_covers/<propertyId>.bin`, up to 10 MiB,
  replaced atomically; the row keeps only the path. Organizational only.
- Responsibility attachments: `vault/responsibility/<id>.bin`, original PDF
  bytes, limited to 10 MiB, immutable after seal; private files are removed
  with their Inspection. Report/receipt files live in `vault/reports` and
  verified export copies in `vault/packages`.
- The database lives at `<filesDir>/vault/vault.db`. The app root is
  `Context.filesDir/vault` on Android and `NSDocumentDirectory/vault` on iOS.
  [iOS storage setup](../../app/shared/src/iosMain/kotlin/vault/api/FilesDir.kt)
  creates the nested directory before Room opens and excludes the entire
  root from backups on every launch, including background launches.
  A setup failure leaves the app available for a retry. A completed erase
  retains the excluded root and the empty database.
- Both mobile platforms check space before rendering a PDF. On iOS the
  check uses the free bytes on the volume that holds the database. The
  estimate and available space stay on the device.
- Derivatives (`preview.webp`, `thumbnail.webp`) are recreatable;
  only originals plus DB rows are authoritative.

## Rules

- `DRAFT | SEALED` only; `SEALED` terminal. Writes to a sealed
  inspection abort except through Occurrence/Addendum (L5).
- Room labels preserve Unicode; `roomKey` is internal and stable.
  `naCategories` records explicitly non-applicable shot categories.
- Startup reconciles DB rows against original files; missing files
  and corrupt rows surface as errors, never silent empty lists.
- Existing `queue.json` records migrate into `evidences` without
  discarding photos (L1.3); the old queue file is then retired.

## Session and sync isolation

- `LocalSession` bundles database, repository, coverage, originals,
  navigation progress and the sync policy. Open via `openLocalSession`;
  `startup()` migrates any legacy queue then reconciles files vs rows. A
  failure keeps the app on an explicit error with a retry, never on an
  empty list.
- `SyncMode.LOCAL_ONLY` (default) disables every network worker through
  the single `uploadsEnabled` gate. `WITH_SERVER_SYNC` keeps the optional
  API integration, which has no screen in local builds.
- UI indicators stay split: `storedLocally` means durable on-device;
  `SyncIndicator (QUEUED | UPLOADING | CONFIRMED | FAILED)` means server
  sync only. `LOCAL_ONLY` never shows a server state.
- `NavigationStore` (`vault/progress.json`, atomic write) restores the
  last inspection/room after process death, outside domain tables.
- `AppContainer` owns one `LocalSession` per process and hands it to every
  screen.
- `vault/pending` holds the photo being taken and what it is for, until its
  row is committed. Startup files or drops what an interrupted process left.

## Capture claims and derivatives (L4)

- Schema v2 adds shutter-time details to `evidences`: `fixAgeMs`,
  `provider`, `accuracyLevel`, `isMocked`, plus a separate EXIF claim
  (`exifLatitude`, `exifLongitude`). Migration v1→v2 is pure ADD COLUMN;
  `MigrationTest` replays a real v1 file through it.
- `LocationTracker` (shared interface; LocationManager on Android,
  Core Location on iOS) reads only the cached fix — capture never waits
  for GPS. Statuses: precise, approximate, denied, disabled, unavailable.
  Reduced permission or a reported horizontal radius over 100 m makes
  the location approximate. Both platforms keep the permission level and
  measured radius separate. If the radius is absent, the permission level
  determines the status and the Report says the radius is unknown.
  Fixes older than 30 s stay labeled stale. A future fix or a nonfinite
  elapsed time has unknown age.
  iOS retains its Core Location delegate and requests foreground one-shot
  refreshes when authorized; permission/fix acquisition never blocks capture.
- EXIF GPS is parsed from JPEG bytes in shared code (`ExifClaim`) and
  never overwrites the fix; gaps over 100 m surface in review. A position
  outside the valid range is no claim at all.
- Derivatives (`derivatives/<id>_thumb.jpg`, `<id>_preview.jpg`) are
  produced at capture from the original, which is never recompressed
  or rotated by the process. Grids decode thumbs with original fallback.

## Verification

- `LocalDatabaseTest` reopens a file-backed DB (force-stop analogue)
  and asserts Inspection, Room, Evidence and Finding survival.
- `make verify-mobile` runs it on JVM; Android/iOS compile the same
  sources via KSP per target.
