# Free local regression fixtures

- [FreeLocalFixture.kt](FreeLocalFixture.kt): reusable synthetic graph using real
  SQLite, original files, installation signing and session restart/cleanup.
- [FreeLocalNetwork.kt](FreeLocalNetwork.kt): no-adapter, expired-hosted-adapter
  and offline contexts; optional mirror calls must produce zero HTTP requests.
- [FreeLocalCoreTest.kt](FreeLocalCoreTest.kt): durable capture, findings,
  coverage, safety validation and terminal signed sealing in every context.
- [FreeLocalPlanRenderer.kt](FreeLocalPlanRenderer.kt): drawing-port test double
  that consumes every photo in the real shared plan; no native PDF drawing.
- [FreeLocalJourneyTest.kt](FreeLocalJourneyTest.kt): assistant decisions,
  entry/exit comparison, Report versions, declarations, ZIP import/export,
  trust separation, unchanged signed bytes and tamper rejection in all contexts.
- [RecordingDriver.kt](RecordingDriver.kt): real SQLite driver that records each
  executed query, to prove that a list never queries per row.
- [JourneyStepTest.kt](JourneyStepTest.kt), [JourneySnapshotTest.kt](JourneySnapshotTest.kt):
  derived step, next missing shot and parity with the seal coverage.
- [InspectionCardsTest.kt](InspectionCardsTest.kt), [InspectionCardListingTest.kt](InspectionCardListingTest.kt):
  card content; ordering, search, stable paging and constant query count.

Run `./gradlew :shared:jvmTest --tests 'vault.local.FreeLocal*'` from `app`.
These are code regressions; account/store lifecycle and native device gates
remain separate. See [C03 execution](../../../../../../../docs/06-roadmap/commercial/c03_execution.md).

## Findings, comparison and Occurrences

- [FindingsFixture.kt](FindingsFixture.kt): file-backed session with real originals
  and signing, plus photos with or without a shot category.
- [LocalFindingsTest.kt](LocalFindingsTest.kt): DRAFT-only edit and removal.
- [FindingRowsTest.kt](FindingRowsTest.kt): order, sealed names, no raw codes.
- [ProblemRemovalTest.kt](ProblemRemovalTest.kt): used types are hidden, never deleted.
- [ProblemPhotoTest.kt](ProblemPhotoTest.kt): a photo without category through
  coverage, Manifest and PDF.
- [EntryReferencesTest.kt](EntryReferencesTest.kt): entry photo per category.
- [CompareSummaryTest.kt](CompareSummaryTest.kt): pairs, tag counts, clearing, standalone exit.
- [OccurrenceRowsTest.kt](OccurrenceRowsTest.kt): Property timeline with photo paths.
- [OccurrenceRemovalTest.kt](OccurrenceRemovalTest.kt): one problem goes with its photos and frees the Property.

## Removal, cleanup and startup

- [InspectionRemovalTest.kt](InspectionRemovalTest.kt): DRAFT and SEALED removal, blocked rows.
- [LinkedInspectionRemovalTest.kt](LinkedInspectionRemovalTest.kt): entry/exit order, tags,
  Tenancy cleanup and rollback.
- [InspectionRemovalFilesTest.kt](InspectionRemovalFilesTest.kt): Report files, shared
  attachment, locks, stubborn files, removal that outlives its screen.
- [PropertyRemovalTest.kt](PropertyRemovalTest.kt): empty delete with cover, archive, restore.
- [ReportRemovalTest.kt](ReportRemovalTest.kt): one Report version with its external copies.
- [OrphanSweepTest.kt](OrphanSweepTest.kt): what a sweep may and may not delete.
- [EraseEverythingTest.kt](EraseEverythingTest.kt): every table of the real schema, every
  file, resumed and refused erase, and the first appearance after recovery.
- [DerivativeStoreTest.kt](DerivativeStoreTest.kt): whole or absent derivatives, one decode
  for simultaneous readers.
- [QueueMigrationTest.kt](QueueMigrationTest.kt): crash at each step without duplicates.
- [LocalSessionTest.kt](LocalSessionTest.kt): startup result with missing photos, one photo
  deleted end to end.

## Starting an Inspection

- [StartFixture.kt](StartFixture.kt): session with a sealed entry, row counts and storage
  that refuses one write.
- [JourneyStartTest.kt](JourneyStartTest.kt): one transaction, rollback, archived Property, prefill.
- [LinkedExitStartTest.kt](LinkedExitStartTest.kt): one exit per Tenancy, copied Rooms, rollback.
- [ExitCandidatesTest.kt](ExitCandidatesTest.kt): which Tenancies may start an exit.
- [InspectionKindChangeTest.kt](InspectionKindChangeTest.kt): entry/technical swap without losing work.
- [ReportPrefillTest.kt](ReportPrefillTest.kt): what is reused and what never is.
- [PropertyMatchTest.kt](PropertyMatchTest.kt): the same address typed differently.
- [RoomSuggestionsTest.kt](RoomSuggestionsTest.kt), [RoomAdditionTest.kt](RoomAdditionTest.kt):
  suggestions, numbering, order after a deletion.
- [RoomChangesTest.kt](RoomChangesTest.kt): a removed exit Room takes its tags along; a move is all or none.

## Finishing an Inspection

- [FinishFixture.kt](FinishFixture.kt): DRAFT Inspection on disk and a renderer the test controls.
- [SealEligibilityTest.kt](SealEligibilityTest.kt): every blocked seal stays DRAFT and says why.
- [SealLimitsTest.kt](SealLimitsTest.kt): photo count and package size, in step with the Manifest reader.
- [InspectionFinisherTest.kt](InspectionFinisherTest.kt): retry, interruption and simultaneous calls.
- [FinishJobsTest.kt](FinishJobsTest.kt): one job per Inspection, cancellation and a closed scope.
- [ReportFailureTest.kt](ReportFailureTest.kt): lost key, no space, no memory (never shown as
  tampering); no row left RENDERING.
- [ReportFileNameTest.kt](ReportFileNameTest.kt): names every file system accepts.

## Report data

- [AuthorProfileTest.kt](AuthorProfileTest.kt): CPF switch, blank fields only, no statement prefilled.
- [ReportAcknowledgementsTest.kt](ReportAcknowledgementsTest.kt): which change clears which declaration.
- [ThemePreferenceTest.kt](ThemePreferenceTest.kt): appearance across restarts and damaged files.
- [ReportIssuesTest.kt](ReportIssuesTest.kt), [ReportProfilesTest.kt](ReportProfilesTest.kt): missing fields and technical ownership.
- [ResponsibilityDocumentTest.kt](ResponsibilityDocumentTest.kt): attached ART/RRT, frozen and tampered.

## Report and PDF

- [PdfPlanFixture.kt](PdfPlanFixture.kt), [PdfImageFixture.kt](PdfImageFixture.kt): synthetic plan input and photo.
- [PdfContractTest.kt](PdfContractTest.kt), [PdfClaimsTest.kt](PdfClaimsTest.kt): plan contents and wording.
- [PdfCoverTest.kt](PdfCoverTest.kt), [PdfSummaryTest.kt](PdfSummaryTest.kt),
  [PdfRoomPagesTest.kt](PdfRoomPagesTest.kt): cover, overview and photo pages.
- [PdfPageBreaksTest.kt](PdfPageBreaksTest.kt), [PdfTextLayoutTest.kt](PdfTextLayoutTest.kt): headings
  that stay with their content, line breaks.
- [PdfOutlineTest.kt](PdfOutlineTest.kt), [PdfOutlineConsistencyTest.kt](PdfOutlineConsistencyTest.kt): page references.
- [PdfPhotoEmbedTest.kt](PdfPhotoEmbedTest.kt): JPEG bytes in place of placeholders.
- [PdfHistoryTest.kt](PdfHistoryTest.kt): Reports of older layouts stay valid.
- [ReportPipelineTest.kt](ReportPipelineTest.kt), [ReportSnapshotTest.kt](ReportSnapshotTest.kt),
  [ReportIdentityTest.kt](ReportIdentityTest.kt): receipt, frozen content and identity.
- [PhotoStampTest.kt](PhotoStampTest.kt), [DeviceDatesTest.kt](DeviceDatesTest.kt): text over the photo and dates.

## Photos

- [PhotoIntakeTest.kt](PhotoIntakeTest.kt): recovered, damaged and repeated shots.
- [OriginalStoreTest.kt](OriginalStoreTest.kt), [RecoveryTest.kt](RecoveryTest.kt): whole files or none.
- [LocationTest.kt](LocationTest.kt), [ExifClaimTest.kt](ExifClaimTest.kt),
  [ExifOrientationTest.kt](ExifOrientationTest.kt): claims of the phone and the file.
- [DisplayCorrectionTest.kt](DisplayCorrectionTest.kt), [DisplayRotationSealTest.kt](DisplayRotationSealTest.kt): turned photos.

## Seal, packages and declarations

- [LocalSealTest.kt](LocalSealTest.kt), [ManifestCodecTest.kt](ManifestCodecTest.kt),
  [SealSignerTest.kt](SealSignerTest.kt), [TrustIssuerTest.kt](TrustIssuerTest.kt).
- [PackageFormatTest.kt](PackageFormatTest.kt), [PackageZipTest.kt](PackageZipTest.kt).
- [ReportDeclarationsTest.kt](ReportDeclarationsTest.kt), [DeclarationRecoveryTest.kt](DeclarationRecoveryTest.kt),
  [CertificateCompatibilityTest.kt](CertificateCompatibilityTest.kt) (foreign chain and signature),
  [CertificateValidationTest.kt](CertificateValidationTest.kt), [RevocationPolicyTest.kt](RevocationPolicyTest.kt),
  [TimestampRecordTest.kt](TimestampRecordTest.kt), [PadesReadinessTest.kt](PadesReadinessTest.kt),
  [ExternalSigningTest.kt](ExternalSigningTest.kt).

## Storage, lists and scale

- [LocalDatabaseTest.kt](LocalDatabaseTest.kt), [MigrationTest.kt](MigrationTest.kt), [LocalVaultTest.kt](LocalVaultTest.kt).
- [OfflineJourneyTest.kt](OfflineJourneyTest.kt): the complete journey without a network.
- [ExitInspectionTest.kt](ExitInspectionTest.kt), [CompareTest.kt](CompareTest.kt), [OccurrenceTest.kt](OccurrenceTest.kt).
- [LocalOverviewsTest.kt](LocalOverviewsTest.kt), [PropertyPhotoTest.kt](PropertyPhotoTest.kt),
  [RoomPresetsTest.kt](RoomPresetsTest.kt), [FindingProblemsTest.kt](FindingProblemsTest.kt).
- [AiInspectorTest.kt](AiInspectorTest.kt), [AiDiffTest.kt](AiDiffTest.kt): hints without a screen.
- [PerformanceFixture.kt](PerformanceFixture.kt), [BulkPerformanceTest.kt](BulkPerformanceTest.kt),
  [ScaleBudgetTest.kt](ScaleBudgetTest.kt), [PerfProbeTest.kt](PerfProbeTest.kt): timings on one machine.
