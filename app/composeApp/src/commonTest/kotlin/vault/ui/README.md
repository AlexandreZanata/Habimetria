# Interface logic tests

Pure logic only: no screen is drawn here. Run
`./gradlew :composeApp:testDebugUnitTest` from `app`.

- `account/`: [AccountDeletionStateTest](account/AccountDeletionStateTest.kt),
  [AccountEntryStateTest](account/AccountEntryStateTest.kt),
  [AccountStage](account/AccountStage.kt),
  [AccountStateTest](account/AccountStateTest.kt),
  [AccountTracesTest](account/AccountTracesTest.kt),
  [AccountWordsTest](account/AccountWordsTest.kt),
  [FakeAccountService](account/FakeAccountService.kt),
  [FakeGoogleEntry](account/FakeGoogleEntry.kt),
  [GoogleMarkTest](account/GoogleMarkTest.kt)
- `brand/`: [ColorContrastTest](brand/ColorContrastTest.kt)
- `capture/`: [CaptureControllerTest](capture/CaptureControllerTest.kt)
- `compare/`: [ComparePairsTest](compare/ComparePairsTest.kt)
- `concluded/`: [ConcludedPageTest](concluded/ConcludedPageTest.kt),
  [DeclarationSavesTest](concluded/DeclarationSavesTest.kt),
  [FailureAdviceTest](concluded/FailureAdviceTest.kt),
  [FileFailureTextTest](concluded/FileFailureTextTest.kt),
  [ReportFixtures](concluded/ReportFixtures.kt),
  [ReportStatusTest](concluded/ReportStatusTest.kt),
  [SignedCopyStateTest](concluded/SignedCopyStateTest.kt)
- `data/`: [AutoSaveTest](data/AutoSaveTest.kt),
  [OpenFormsTest](data/OpenFormsTest.kt),
  [PersonalNumbersTest](data/PersonalNumbersTest.kt),
  [ProfileFormTest](data/ProfileFormTest.kt),
  [ReportDraftTest](data/ReportDraftTest.kt),
  [ReportFixture](data/ReportFixture.kt),
  [ReportSectionTest](data/ReportSectionTest.kt)
- `drive/`: [DriveDeletionTest](drive/DriveDeletionTest.kt),
  [DriveFlowTest](drive/DriveFlowTest.kt),
  [DriveLeavingTest](drive/DriveLeavingTest.kt),
  [DrivePanelStateTest](drive/DrivePanelStateTest.kt),
  [DriveRequestsTest](drive/DriveRequestsTest.kt),
  [DriveWordsTest](drive/DriveWordsTest.kt),
  [FakeDriveExport](drive/FakeDriveExport.kt)
- `home/`: [RecoveredPhotosTextTest](home/RecoveredPhotosTextTest.kt),
  [StillMissingTest](home/StillMissingTest.kt)
- `inspection/`: [InspectionStringsTest](inspection/InspectionStringsTest.kt)
- `photos/`: [NextActionTest](photos/NextActionTest.kt),
  [PhotoDetailsStringsTest](photos/PhotoDetailsStringsTest.kt),
  [PhotoFixtures](photos/PhotoFixtures.kt),
  [ProblemDraftsTest](photos/ProblemDraftsTest.kt),
  [RoomCaptureTest](photos/RoomCaptureTest.kt),
  [RoomPhotosTest](photos/RoomPhotosTest.kt),
  [ViewerPagesTest](photos/ViewerPagesTest.kt)
- `property/`: [NextPropertyActionTest](property/NextPropertyActionTest.kt),
  [OccurrenceDraftTest](property/OccurrenceDraftTest.kt),
  [PropertyTextTest](property/PropertyTextTest.kt),
  [PropertyTimelineTest](property/PropertyTimelineTest.kt),
  [TimelineFixture](property/TimelineFixture.kt)
- `review/`: [FinishProblemTest](review/FinishProblemTest.kt),
  [ReviewActionTest](review/ReviewActionTest.kt),
  [ReviewChangesTest](review/ReviewChangesTest.kt)
- `settings/`: [EraseTellingTest](settings/EraseTellingTest.kt),
  [LicenseNoticesTest](settings/LicenseNoticesTest.kt),
  [ProblemNameTest](settings/ProblemNameTest.kt)
- `shell/`: [MessageDurationTest](shell/MessageDurationTest.kt)
- `start/`: [AddressFormTest](start/AddressFormTest.kt),
  [KindTargetTest](start/KindTargetTest.kt),
  [PropertySearchTest](start/PropertySearchTest.kt),
  [RoomMarkingTest](start/RoomMarkingTest.kt),
  [StartAnswersTest](start/StartAnswersTest.kt),
  [StartedExitsTest](start/StartedExitsTest.kt)
- `verify/`: [VerdictTextTest](verify/VerdictTextTest.kt),
  [VerifyTextTest](verify/VerifyTextTest.kt)
