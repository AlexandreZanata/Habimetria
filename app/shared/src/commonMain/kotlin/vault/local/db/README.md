# Local database

VaultEntities.kt is split into:

- [LocalProperty.kt](LocalProperty.kt)
- [LocalTenancy.kt](LocalTenancy.kt)
- [LocalInspection.kt](LocalInspection.kt)
- [LocalRoom.kt](LocalRoom.kt)
- [LocalEvidence.kt](LocalEvidence.kt)
- [LocalManifest.kt](LocalManifest.kt)
- [LocalReport.kt](LocalReport.kt)
- [LocalOccurrence.kt](LocalOccurrence.kt)
- [OccurrenceAttachment.kt](OccurrenceAttachment.kt)
- [Comparison.kt](Comparison.kt)
- [VisualDiff.kt](VisualDiff.kt)
- [AiSuggestion.kt](AiSuggestion.kt)
- [TrustedIssuer.kt](TrustedIssuer.kt)
- [LocalFinding.kt](LocalFinding.kt)
- [LocalFindingProblem.kt](LocalFindingProblem.kt)
- [LocalRoomPreset.kt](LocalRoomPreset.kt): Settings-managed preset room names.

VaultDaos.kt is split into:

- [PropertyDao.kt](PropertyDao.kt)
- [TenancyDao.kt](TenancyDao.kt)
- [InspectionDao.kt](InspectionDao.kt)
- [RoomDao.kt](RoomDao.kt)
- [EvidenceDao.kt](EvidenceDao.kt)
- [ManifestDao.kt](ManifestDao.kt)
- [OccurrenceDao.kt](OccurrenceDao.kt)
- [OccurrenceAttachmentDao.kt](OccurrenceAttachmentDao.kt)
- [OccurrenceRowDao.kt](OccurrenceRowDao.kt): bulk reads of a Property timeline with its photos.
- [ComparisonDao.kt](ComparisonDao.kt)
- [AiSuggestionDao.kt](AiSuggestionDao.kt)
- [VisualDiffDao.kt](VisualDiffDao.kt)
- [TrustDao.kt](TrustDao.kt)
- [ReportDao.kt](ReportDao.kt)
- [FindingDao.kt](FindingDao.kt)
- [FindingDetail.kt](FindingDetail.kt): one Finding joined with its Room, photo and current problem name.
- [FindingProblemDao.kt](FindingProblemDao.kt)
- [RoomPresetDao.kt](RoomPresetDao.kt)
- [JourneyCreationDao.kt](JourneyCreationDao.kt): one transaction for everything a new Inspection needs.
- [ExitCandidateDao.kt](ExitCandidateDao.kt): Tenancies whose sealed entry has no exit yet.
- [InspectionKindChangeDao.kt](InspectionKindChangeDao.kt): entry/technical relink of one DRAFT in one transaction.
- [RoomCount.kt](RoomCount.kt)
- [InspectionRemovalDao.kt](InspectionRemovalDao.kt): block reasons and the one-transaction Inspection delete.
- [PropertyRemovalDao.kt](PropertyRemovalDao.kt): eligibility, empty delete, archive and restore.
- [StoredFileOwnersDao.kt](StoredFileOwnersDao.kt): row ids that still own files on disk.
- [EraseDao.kt](EraseDao.kt): every row of every table in one transaction; new tables must be added here.
- [QueueImportDao.kt](QueueImportDao.kt): all rows of the retired queue import, or none.

VaultMigrations.kt is split into:

- [Migration12.kt](Migration12.kt)
- [Migration23.kt](Migration23.kt)
- [Migration34.kt](Migration34.kt)
- [Migration45.kt](Migration45.kt)
- [Migration67.kt](Migration67.kt)
- [Migration78.kt](Migration78.kt)
- [Migration89.kt](Migration89.kt)
- [Migration910.kt](Migration910.kt)
- [Migration1011.kt](Migration1011.kt)
- [Migration56.kt](Migration56.kt)
- [Migration1112.kt](Migration1112.kt)
- [Migration1213.kt](Migration1213.kt)
- [Migration1314.kt](Migration1314.kt)
- [Migration1415.kt](Migration1415.kt)

- [Migration1516.kt](Migration1516.kt): optional Tenancy, direct Property, report details and Report history.
- [Migration1617.kt](Migration1617.kt): manual display rotation for photo orientation correction.
- [Migration1718.kt](Migration1718.kt): room_presets table for Settings-managed preset rooms.
- [Migration1819.kt](Migration1819.kt): nullable properties.photoPath cover photo.
- [InspectionReportDetails.kt](InspectionReportDetails.kt): DRAFT report details.
- [InspectionProgressDao.kt](InspectionProgressDao.kt): bulk reads behind Inspection cards and the journey snapshot; queries only, never Manifests.
