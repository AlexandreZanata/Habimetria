# Local application core

[Database definitions and migrations](db/README.md).

[LocalSession.kt](LocalSession.kt) opens the database and builds every
repository once. [Platform.kt](Platform.kt) supplies IDs and device time.
[LocalVault.kt](LocalVault.kt) keeps `LocalVaultRepository`, which delegates to:

- [LocalValueTypes.kt](LocalValueTypes.kt)
- [LocalWriteGuard.kt](LocalWriteGuard.kt)
- [LocalProperties.kt](LocalProperties.kt)
- [LocalInspections.kt](LocalInspections.kt)
- [LocalRooms.kt](LocalRooms.kt)
- [LocalEvidences.kt](LocalEvidences.kt)
- [LocalFindings.kt](LocalFindings.kt): DRAFT-only add, edit and removal of Findings.

- [ShotCategory.kt](ShotCategory.kt): the five suggested shots.
- [ReportDetails.kt](ReportDetails.kt): reviewed report metadata and validation.
- [ReportIssues.kt](ReportIssues.kt): every missing or invalid report field, in form order, in parity with sealing validation.
- [AuthorProfile.kt](AuthorProfile.kt): device-local author defaults, copied into blank fields of a new draft.
- [ReportAcknowledgements.kt](ReportAcknowledgements.kt): declarations that fall when the data they declare changes.
- [ThemePreference.kt](ThemePreference.kt): the session's appearance and saved choice, including interrupted erase recovery.
- [SealEligibility.kt](SealEligibility.kt): every reason that stops sealing, from rows only or with all originals opened.
- [SealLimits.kt](SealLimits.kt): photo count and package size limits checked before the terminal seal.
- [InspectionFinisher.kt](InspectionFinisher.kt): seal, then PDF, as two results that can be retried.
- [FinishJobs.kt](FinishJobs.kt): one observable finishing job per Inspection, independent of screens.
- [ReportFailure.kt](ReportFailure.kt): typed causes of a missing PDF, so the interface can say what helps.
- [FreeSpace.kt](FreeSpace.kt): optional storage probe consulted before rendering.
- [ReportFileName.kt](ReportFileName.kt): readable name for shared copies and, by the same rules, for [Google Drive](../drive/README.md).
- [RoomPresets.kt](RoomPresets.kt): Settings-managed preset room names copied into DRAFT inspections on demand.
- [RoomSuggestions.kt](RoomSuggestions.kt): suggested Room names and the next free label ([test](../../../../commonTest/kotlin/vault/local/RoomSuggestionsTest.kt)).
- [JourneyStart.kt](JourneyStart.kt): starts an Inspection in one transaction, or opens the exit of a Tenancy ([test](../../../../commonTest/kotlin/vault/local/JourneyStartTest.kt)).
- [LinkedExits.kt](LinkedExits.kt): rows of an exit mirrored from its sealed entry ([test](../../../../commonTest/kotlin/vault/local/LinkedExitStartTest.kt)).
- [ExitCandidates.kt](ExitCandidates.kt): Tenancies ready for an exit ([test](../../../../commonTest/kotlin/vault/local/ExitCandidatesTest.kt)).
- [InspectionKindChange.kt](InspectionKindChange.kt): moves a DRAFT between entry and technical ([test](../../../../commonTest/kotlin/vault/local/InspectionKindChangeTest.kt)).
- [TechnicalDefaultsRemoval.kt](TechnicalDefaultsRemoval.kt): takes author defaults back when a technical draft becomes a rental.
- [ReportPrefill.kt](ReportPrefill.kt): report data a new Inspection already knows ([test](../../../../commonTest/kotlin/vault/local/ReportPrefillTest.kt)).
- [ActiveProperty.kt](ActiveProperty.kt): refuses new Inspections on an archived Property.
- [PropertyMatch.kt](PropertyMatch.kt): recognizes an address typed again ([test](../../../../commonTest/kotlin/vault/local/PropertyMatchTest.kt)).
- [ComparableText.kt](ComparableText.kt): case, accent and spacing tolerant comparison.
- [FindingProblems.kt](FindingProblems.kt): problem types; one that was ever used is hidden, never deleted.
- [FindingRows.kt](FindingRows.kt): named Findings in the order the PDF numbers them, with sealed names.
- [EntryReferences.kt](EntryReferences.kt): entry photo per category for a linked exit Room.
- [Compare.kt](Compare.kt): entry/exit pairs, tags and their summary; tags enter no document.
- [Occurrences.kt](Occurrences.kt): records a problem noticed after an Inspection.
- [OccurrenceRows.kt](OccurrenceRows.kt): Property timeline of problems noticed after an Inspection, with photo paths.
- [OccurrenceRemoval.kt](OccurrenceRemoval.kt): removes one of those problems with its photos.
- [PropertyCovers.kt](PropertyCovers.kt): durable per-property cover photo files.
- [LocalWriteLock.kt](LocalWriteLock.kt): draft writes serialized with seal.
- [JourneyStep.kt](JourneyStep.kt): the four journey steps and the rule that derives the current one from rows.
- [JourneySnapshot.kt](JourneySnapshot.kt): per-Room progress and the next missing shot for the Photos and Review steps.
- [InspectionCards.kt](InspectionCards.kt): Inspection rows with counts, step and shareable Report for the home and Property lists, with search.
- [VaultCoverage.kt](VaultCoverage.kt): the single coverage rule over distinct applicable shot categories.
- [ManifestEncoding.kt](ManifestEncoding.kt): canonical numbers and JSON quoting.
- [ManifestCodec.kt](ManifestCodec.kt), [ManifestSnapshot.kt](ManifestSnapshot.kt): the signed payload, written and read back.
- [LocalSeal.kt](LocalSeal.kt): freezes and signs the snapshot of an Inspection.
- [CertificateFields.kt](CertificateFields.kt) reads bounded X.509 fields for the iOS signing adapter.
- [SealSigner.kt](SealSigner.kt), [SignerMaterial.kt](SignerMaterial.kt), [TrustIssuer.kt](TrustIssuer.kt): installation key, its public material and publisher trust.
- [LocalOverviews.kt](LocalOverviews.kt): aggregated rows for Properties.
- [NavigationStore.kt](NavigationStore.kt): the place in the app, kept across process death.
- [AiInspector.kt](AiInspector.kt), [AiDiff.kt](AiDiff.kt): offline hints kept without a screen in this version.

Tests: [ReportProfilesTest.kt](../../../../commonTest/kotlin/vault/local/ReportProfilesTest.kt) covers technical ownership, frozen details and immutable Report history.

- [PackageFormat.kt](PackageFormat.kt), [PackageEnvelope.kt](PackageEnvelope.kt): names, versions and the QR reference of a package.
- [PackageExporter.kt](PackageExporter.kt): complete folder of one Report, deleted once it is zipped.
- [PackageVerifier.kt](PackageVerifier.kt): separate verdict for each part of a package.
- [PackageZip.kt](PackageZip.kt): streaming portable ZIP export and limits.
- [PackageZipImport.kt](PackageZipImport.kt): bounded allowlisted ZIP extraction.

- [ResponsibilityDocument.kt](ResponsibilityDocument.kt): immutable ART/RRT PDF attachment and digest binding.

- [InspectionKinds.kt](InspectionKinds.kt): stored codes of the three Inspection kinds.
- [DeviceDates.kt](DeviceDates.kt): dates as people read them, for the app and the PDF.
- [PendingCaptures.kt](PendingCaptures.kt): durable record of a shot handed to the camera app.
- [PhotoIntake.kt](PhotoIntake.kt): files one photo end to end and recovers shots after process death.
- [JpegCompleteness.kt](JpegCompleteness.kt): detects files truncated by a killed camera.
- [OriginalStore.kt](OriginalStore.kt): exact original bytes, written whole and checked by digest.
- [Location.kt](Location.kt), [ExifClaim.kt](ExifClaim.kt), [ExifOrientation.kt](ExifOrientation.kt): what the phone and the photo file claim about place and position.
- [Derivatives.kt](Derivatives.kt): recreatable thumbnail and preview, published whole and rebuilt when broken.
- [BlockingLock.kt](BlockingLock.kt): reentrant lock for file work reached from non-suspending code.
- [PhotoDisplay.kt](PhotoDisplay.kt): frozen encoded/display dimensions and EXIF metadata.
- [PhotoStamp.kt](PhotoStamp.kt): on-photo location stamp lines (time, place, device GPS) for PDF overlay.

- [DisplayCorrection.kt](DisplayCorrection.kt): DRAFT-only manual rotation, frozen in Manifest v5.

## Removal, cleanup and startup

- [InspectionRemoval.kt](InspectionRemoval.kt): one Inspection with its files; entry kept while its exit exists.
- [PropertyRemoval.kt](PropertyRemoval.kt): empty Property with its cover, archive and restore.
- [ReportRemoval.kt](ReportRemoval.kt): every file one Report leaves on disk.
- [EraseEverything.kt](EraseEverything.kt): all rows, then all files, resumable; keeps the installation key.
- [OrphanSweep.kt](OrphanSweep.kt): deletes old files whose row is gone, after pending captures are resolved.
- [AfterCommitCleanup.kt](AfterCommitCleanup.kt): file cleanup that never undoes a committed removal.
- [SessionStartup.kt](SessionStartup.kt): startup checks and their typed result, with missing photos.
- [QueueMigration.kt](QueueMigration.kt): repeatable import of the retired capture queue.

## Report and PDF

- [ReportGenerator.kt](ReportGenerator.kt): one Report version from a sealed Inspection, verified before use.
- [ReportPipeline.kt](ReportPipeline.kt), [ReportArtifacts.kt](ReportArtifacts.kt): signed receipt and files of a version.
- [ReportSources.kt](ReportSources.kt): reads and checks the bytes that are drawn.
- [ReportClaims.kt](ReportClaims.kt): every sentence about time, place and category.
- [PdfContract.kt](PdfContract.kt), [PdfTypes.kt](PdfTypes.kt): platform-neutral page plan and its measures.
- [PdfPagination.kt](PdfPagination.kt), [PdfTextLayout.kt](PdfTextLayout.kt), [PdfFields.kt](PdfFields.kt): page flow, line breaks and labelled values.
- [PdfReportDetails.kt](PdfReportDetails.kt): identification section from the frozen details.

## Authorship and editorial extension

- [PersonalIdentification.kt](PersonalIdentification.kt): optional CPF/contact and presentation masking.
- [ReportContext.kt](ReportContext.kt): frozen context, calendar and professional applicability declarations.
- [PdfCover.kt](PdfCover.kt): cover composition and architectural illustration.
- [PdfPageChrome.kt](PdfPageChrome.kt): shared logo, masthead and final page numbering.
- [PdfSummary.kt](PdfSummary.kt): physical Room index, observations and category coverage.
- [PdfPhotoEmbed.kt](PdfPhotoEmbed.kt): puts prepared JPEG bytes in place of drawn placeholders.
- [JpegFrame.kt](JpegFrame.kt): JPEG size and channels without decoding.
- [PdfRoomPages.kt](PdfRoomPages.kt): photo pages and linked Finding panels.
- [PdfIntegrity.kt](PdfIntegrity.kt): QR identity, digests and receipt instructions.
- [PersonalCertificate.kt](PersonalCertificate.kt): certificate identity/proof and platform signing capability.
- [CertificateValidation.kt](CertificateValidation.kt): separate chain/validity/revocation/time/trust verdicts.
- [RevocationPolicy.kt](RevocationPolicy.kt): offline UNKNOWN revocation, no fabricated GOOD/REVOKED.
- [TimestampRecord.kt](TimestampRecord.kt): optional contracted ACT token binding, ABSENT versus EXTERNAL.
- [PadesReadiness.kt](PadesReadiness.kt): PDF readiness for external PAdES without local embedding.
- [ExternalSigning.kt](ExternalSigning.kt): honest external PAdES/Gov.br/ACT handoffs preserving READY.
- [PdfOutline.kt](PdfOutline.kt): logical navigation outline; contents page stays portable.
- [ShareDeclaration.kt](ShareDeclaration.kt): Report-bound intents, index and verdict types.
- [ReportArtifactLock.kt](ReportArtifactLock.kt): serialized artifact mutations.
- [ReportDeclarations.kt](ReportDeclarations.kt): append, signed-index commit and bounded recovery.
- [DeclarationVerifier.kt](DeclarationVerifier.kt): exact set/chain/signature checks.

Code tests: [ReportIdentityTest.kt](../../../../commonTest/kotlin/vault/local/ReportIdentityTest.kt),
[ReportDeclarationsTest.kt](../../../../commonTest/kotlin/vault/local/ReportDeclarationsTest.kt),
[DeclarationRecoveryTest.kt](../../../../commonTest/kotlin/vault/local/DeclarationRecoveryTest.kt).

Commercial free-journey regressions: [fixtures and tests](../../../../commonTest/kotlin/vault/local/README.md).
