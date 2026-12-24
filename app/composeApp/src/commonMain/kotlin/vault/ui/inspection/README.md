# Pieces that several screens share about one Inspection

Behavior: [local_navigation_ux.md](../../../../../../../../docs/02-product/local_navigation_ux.md).

- [DeleteInspectionDialog.kt](DeleteInspectionDialog.kt): Removes one
  Inspection after saying exactly what goes with it.
- [DeletingStatus.kt](DeletingStatus.kt): Why a confirmed deletion has not
  ended.
- [InspectionCardView.kt](InspectionCardView.kt): One Inspection in a list:
  where, what, how far, and the single next thing to do.
- [InspectionDeletion.kt](InspectionDeletion.kt): Removes one Inspection and
  everything this process still remembers about it.
- [InspectionNavigation.kt](InspectionNavigation.kt): Opens an Inspection
  where it stands: the result page when SEALED, otherwise the step that still
  has something to do.
- [InspectionStrings.kt](InspectionStrings.kt): Text of the pieces that
  several screens share about one Inspection.
- [ReportHandOff.kt](ReportHandOff.kt): Opens or shares a finished PDF,
  checked against its receipt every time.
- [StartExitDialog.kt](StartExitDialog.kt): Explains the exit before creating
  it: same Rooms, entry photo beside each new one, and a comparison that never
  assigns liability.
