# Google Drive tests

No test reaches Google. Reports, originals, signatures and SQLite are real files.

- [FakeDrive.kt](FakeDrive.kt): a small Drive behind Ktor's `MockEngine`: IDs that work once,
  trash, digests, refused, delayed and lost answers.
- [DriveFixture.kt](DriveFixture.kt): one concluded Inspection, with fake permission and schedule.
- [DriveTreeTest.kt](DriveTreeTest.kt): exact folders and names; photos later, new version, same address twice.
- [DriveNamesTest.kt](DriveNamesTest.kt): numbers, long names and refused characters.
- [DriveResumeTest.kt](DriveResumeTest.kt): every request lost in three ways, never a duplicate.
- [DriveInterruptionTest.kt](DriveInterruptionTest.kt): cancel, deletions, disconnect, full erase and a lost
  folder during every request.
- [DriveProblemsTest.kt](DriveProblemsTest.kt): what the user is told; altered and missing files.
- [DriveFolderChangesTest.kt](DriveFolderChangesTest.kt): folders and files renamed, moved, trashed, replaced and deleted.
- [DriveQueueTest.kt](DriveQueueTest.kt): taps and another account while sending.
- [DriveScheduleTest.kt](DriveScheduleTest.kt): when the system is asked for a run, and when it is not.
- [DriveWorkerTest.kt](DriveWorkerTest.kt) exercises cold launch, overlapping
  wakeups, cancellation, retry, permission loss and full erase.
- [DriveConnectionTest.kt](DriveConnectionTest.kt): answers of Google's screen and of the silent token.
- [DriveStateStoreTest.kt](DriveStateStoreTest.kt): restart, damaged file, full phone, full erase, no secrets.
- [DriveMemoryTest.kt](DriveMemoryTest.kt): 50 MB sent in pieces; a PDF that leaves without reading the photos.
- [DriveApiTest.kt](DriveApiTest.kt): upload requests, foreign addresses, redirects and error reasons.

Run `:shared:jvmTest --tests 'vault.drive.*'` from `app`. A real account, the size of real
photos over a mobile network and Google's own screens need a device.
