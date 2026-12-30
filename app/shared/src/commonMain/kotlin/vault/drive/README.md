# Saving a Report in the user's Google Drive

Behavior: [Google Drive](../../../../../../../docs/02-product/google_drive.md). Rules
and facts: [drive export](../../../../../../../docs/03-architecture/drive_export.md).
The platform adapters live in `app/composeApp`; no vault table is changed here.

## Contract

- [DriveExport.kt](DriveExport.kt): what the interface sees.
- [DriveAccess.kt](DriveAccess.kt): the two platform ports, permission and later runs.
- [DriveWorker.kt](DriveWorker.kt) handles queue inspection, expiry and
  overlapping grants of execution time from the iOS host.
- [GoogleDriveExport.kt](GoogleDriveExport.kt): the implementation, one per process. `save`,
  `cancel`, `retry`, `connect`, `setWifiOnly` and `forget` throw `okio.IOException` when the
  phone cannot write the state; nothing changed then.

## What is remembered

- [DriveState.kt](DriveState.kt): account, options, IDs and one entry per Report.
- [DriveKeys.kt](DriveKeys.kt): the keys that find a folder or file again.
- [DriveQueueChanges.kt](DriveQueueChanges.kt): what taps and the end of a sending change.
- [DriveContentChanges.kt](DriveContentChanges.kt): what is learned about folders and files.
- [DriveStateStore.kt](DriveStateStore.kt): `vault/drive/state.json`, replaced whole, under the
  lock that the full erase also holds.

## What is sent

- [DrivePlan.kt](DrivePlan.kt): folders and files of one Report, from the frozen Manifest only.
- [DriveNames.kt](DriveNames.kt): names people read, safe on synced computers.
- [DriveSources.kt](DriveSources.kt): Report rows, and local files checked before they leave.

## How it is sent

- [DriveRunner.kt](DriveRunner.kt): one pass over the queue; lets go when the user cancels.
- [DriveDelivery.kt](DriveDelivery.kt): one Report, from its folders to the last photo. A file that an
  earlier tap saved is looked up in the Drive again, and sent only when it is gone or changed.
- [DriveCalls.kt](DriveCalls.kt): token in memory, one renewal and a few short waits. Each new token is
  checked for its account before it is used.
- [DriveApi.kt](DriveApi.kt): the requests to Google; [DriveItem.kt](DriveItem.kt) is its answer.
- [DriveUpload.kt](DriveUpload.kt): a file read from disk while it is sent.
- [DriveHttp.kt](DriveHttp.kt): no redirects, limited answers and time.
- [DriveFault.kt](DriveFault.kt), [DriveErrorAnswer.kt](DriveErrorAnswer.kt): what a refusal means,
  decided by the reason Google gives.

Tests: [fixtures and tests](../../../../commonTest/kotlin/vault/drive/README.md).
