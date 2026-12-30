# Capture UX — Photos First, Zero Friction

The journey and its words are defined in
[capture flow](../02-product/capture-flow.md). This file defines how a photo
is taken, saved and shown.

## Rules

1. No signup, payment or network before value.
2. One question and one primary action per screen, pinned at the bottom.
3. Finding: `photo + type + optional note`. No mandatory text.
4. Progress is said in words (`Faltam piso e teto`), never as a percentage,
   and is always computed from distinct applicable categories.
5. Suggested shots are never mandatory and never block finishing.

## Taking a photo

- On Android, `Fotografar` opens the system camera without a camera permission.
  On iOS the [native camera](../../app/iosApp/CameraViewController.swift)
  requests camera access on demand and shows a full-screen AVFoundation
  viewfinder with touch focus, flash where available, shutter and cancel.
  The camera writes its original JPEG atomically into pending storage.
  Neither platform puts Evidence in the public photo library.
- Before the camera opens, the app writes what the photo is for (Inspection,
  Room, category) and gives the camera a private file. If Android closes the
  app meanwhile, the next start files the photo where it belongs and says
  `Foto recuperada`.
- `CaptureController` runs in the process scope: rotation, a phone call or
  leaving the screen never drop a photo already taken. One capture at a time.
- Order of saving: original (exact bytes), database row, thumbnails. If the
  camera wrote the file but the app cannot read it yet, or the row cannot be
  saved, keep the pending shot for `Tentar salvar de novo`. Retry and startup
  recovery both require a complete JPEG. An explicit camera cancellation or
  permission refusal discards the pending files.
- Closing the camera without a photo says nothing. Every other failure says
  what happened and whether the photo is safe. An unavailable camera gets
  the same message on both platforms, independent of how capture opens.
- `Foto salva neste celular` appears only after the row is committed. It stays
  beside the photo until the next one, never over the pinned button. A photo
  can be undone right after it is taken, while it has no Finding, and deleted
  later with confirmation.

## Location

- Asked once, before the first photo, with its reason on screen:
  `Permitir localização` or `Agora não`. Never at launch.
- Refusing never blocks a photo. The status is recorded as denied, or
  disabled if device location services are off. On iOS, only the affirmative
  answer requests foreground authorization from Core Location. After
  `Agora não`, the user can request it later in `Ajustes > Privacidade`
  if the OS still has no decision. There is no repeat prompt during capture.
- A fresh position is requested when the camera opens. Saving never waits for
  it: the last known fix is stored with its age and precision.

## Showing photos

- Grids and lists use thumbnails, decoded away from the main thread.
- The viewer is full screen, zooms, moves between the photos of the Room and
  offers rotate, add problem and delete while DRAFT.
- Rotation is a display correction. Original bytes never change.
- A missing file shows a named placeholder, blocks finishing and points to
  the photo that must be removed or taken again.

## Accessibility

- 48 dp targets, labels that wrap at large font scale, and a text for every
  photo with its Room and category.
- Result messages are live regions. Color never carries progress alone.
- Device visual and accessibility acceptance remain manual checks.
