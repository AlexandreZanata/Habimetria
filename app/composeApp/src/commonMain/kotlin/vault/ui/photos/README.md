# Step 2, `Fotos`

Behavior: [capture-flow.md](../../../../../../../../docs/02-product/capture-flow.md).

- [EntryComparison.kt](EntryComparison.kt): How this shot looked at the entry,
  so the same angle can be repeated.
- [FooterActions.kt](FooterActions.kt): The main action and the one that is
  always available.
- [NextAction.kt](NextAction.kt): The single pinned action of the Room list
  and of one Room.
- [PhotoDetailsStrings.kt](PhotoDetailsStrings.kt): What the phone informed
  about one photo, in words.
- [PhotoEditing.kt](PhotoEditing.kt): Deletes one photo and what only made
  sense with it.
- [PhotoStrip.kt](PhotoStrip.kt): Photos of one shot.
- [PhotoTaker.kt](PhotoTaker.kt): Opens the camera for any screen.
- [PhotoViewer.kt](PhotoViewer.kt): Full-screen photos of one Inspection,
  starting at `startId`.
- [PhotosStrings.kt](PhotosStrings.kt): Text of the photo step, the viewer and
  the problem sheet.
- [ProblemDrafts.kt](ProblemDrafts.kt): A note typed in the problem sheet and
  not saved yet.
- [ProblemSheet.kt](ProblemSheet.kt): Marks a problem on one photo, or edits
  `finding`.
- [RoomActions.kt](RoomActions.kt): What the pieces of the Room screen can ask
  for.
- [RoomCapture.kt](RoomCapture.kt): What the last capture means for one Room.
- [RoomCard.kt](RoomCard.kt): One Room in the list: its picture, name and what
  is missing, in words.
- [RoomContent.kt](RoomContent.kt): Content of one Room: suggested shots, then
  problems.
- [RoomData.kt](RoomData.kt): Everything the Room screen shows, read in one
  go.
- [RoomEditing.kt](RoomEditing.kt): Adding, renaming and removing Rooms while
  the Inspection is a DRAFT.
- [RoomFooter.kt](RoomFooter.kt): The next missing shot, or where to go once
  the Room is ready.
- [RoomOverlays.kt](RoomOverlays.kt): What opens above the Room: the viewer,
  the entry photo and the problem sheet, which waits for its rows so it never
  opens empty.
- [RoomPhotos.kt](RoomPhotos.kt): Photos of one Room as the screen shows them:
  by suggested shot, then the ones without a shot, which are the photos of
  problems.
- [RoomProblems.kt](RoomProblems.kt): What was found in the Room, including
  photos taken for a problem that still have none marked.
- [RoomScreen.kt](RoomScreen.kt): One Room: the five suggested shots, what was
  found in it, and one button for the next photo.
- [RoomScreenState.kt](RoomScreenState.kt): What is open on the Room screen
  and which photo was just saved.
- [RoomsLoading.kt](RoomsLoading.kt): Shown by the Room list and by one Room
  until their first data arrives, or with the reason when it cannot.
- [RoomsScreen.kt](RoomsScreen.kt): Step 2: every Room with what it still
  needs.
- [SavedPhoto.kt](SavedPhoto.kt): Says that the photo is safe, right where it
  was taken, and stays until the next one: no timeout to beat and nothing over
  the main button.
- [ShotCard.kt](ShotCard.kt): One suggested shot: what to photograph, the
  photos already taken and, in an exit, how it looked at the entry and what
  changed.
- [TechnicalDetails.kt](TechnicalDetails.kt): Time and place as the phone
  informed them, closed by default.
- [ViewerBar.kt](ViewerBar.kt): Over the dark background in both themes: which
  photo this is and how to move, for hands that cannot swipe too.
- [ViewerData.kt](ViewerData.kt): Photos of one Inspection with what the
  viewer says about each.
- [ViewerOverlays.kt](ViewerOverlays.kt): Questions about the photo on screen:
  its problem and its deletion.
- [ViewerPages.kt](ViewerPages.kt): Where the viewer goes when the photo at
  `index` of `count` is deleted: the one that takes its place, or the new last
  one.
- [ViewerPanel.kt](ViewerPanel.kt): What is known about the photo on screen
  and what can be done with it.
- [ViewerState.kt](ViewerState.kt): What is open over the photo.
- [ZoomablePhoto.kt](ZoomablePhoto.kt): Pinch or double tap to look closer.
