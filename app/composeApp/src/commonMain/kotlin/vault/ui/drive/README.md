# Saving a Report in the user's Google Drive

Behavior: [google_drive.md](../../../../../../../../docs/02-product/google_drive.md).
How it is built: [drive_export.md](../../../../../../../../docs/03-architecture/drive_export.md).

Screens see only `DriveExport`; nothing here calls the network. A null
`AppContainer.drive` hides all of it.

- [DriveDisclosure.kt](DriveDisclosure.kt): What is saved,
  where and who sees it, read before Google's own screen.
- [DisconnectDialog.kt](DisconnectDialog.kt): Says what stops and what stays
  before giving the permission back.
- [DriveActions.kt](DriveActions.kt): Changes the queue in the application
  scope.
- [DriveAdvice.kt](DriveAdvice.kt): Why something did not work and the one
  thing that helps.
- [DriveChoice.kt](DriveChoice.kt): `Só o PDF` or `PDF e fotos originais`.
- [DriveDeletion.kt](DriveDeletion.kt): What deleting on the phone does to
  the queue, without ever holding back the deletion.
- [DriveFlow.kt](DriveFlow.kt): What the user asked for and how far it got,
  kept while Google's screen is open.
- [DriveLeaving.kt](DriveLeaving.kt): Disconnecting, which outlives the screen
  that asked for it.
- [DrivePanel.kt](DrivePanel.kt): Where the copy of one Report stands, on the
  concluded page.
- [DrivePanelState.kt](DrivePanelState.kt): What that panel says and offers.
- [DriveRequests.kt](DriveRequests.kt): The question to Google, which
  outlives the screen that made it.
- [DriveSettingsStrings.kt](DriveSettingsStrings.kt): Text of `Ajustes` >
  `Google Drive` and of deletions.
- [DriveSheet.kt](DriveSheet.kt): From the tap to the queue: explain, connect,
  choose.
- [DriveStrings.kt](DriveStrings.kt): Text of the panel and of the sheet.
- [GoogleDriveScreen.kt](GoogleDriveScreen.kt): `Ajustes` > `Google Drive`.
