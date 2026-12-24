# Local Removal — Property, Inspection and Everything

Status: U07 implemented (visibility v14 + transactional delete/archive/restore);
U08 implemented (Imóveis confirmation, durable feedback, navigation revalidation);
U09 implemented (archived filter/restore, creation guard, history labels,
shared startup trail validation). Inspection removal, the file sweep and
the full erase are implemented in `vault.local`, with their screens in
`vault.ui.inspection` and `vault.ui.settings`. Companion to the
[UX contract](../02-product/local_navigation_ux.md) and
[execution backlog](../06-roadmap/local_usability_plan.md).

## Removal policy

- A Property with no Tenancy, Inspection, Occurrence or optional mirror
  reference may be permanently deleted after explicit confirmation.
- A Property with history exposes `Arquivar imóvel`. Archiving hides it
  from active Property pickers and lists and permits `Restaurar imóvel`.
  Existing DRAFT Inspections remain resumable through archived history.
  Creating a new Inspection requires restoring the Property first.
- Archiving preserves every related row, original, Manifest, Report,
  receipt, comparison and mirror link. It does not change signed bytes.
- SEALED remains terminal. Deleting a Property never cascades into its
  Inspections, and archive visibility is not an Inspection state.
- A populated Property is emptied by its owner, one confirmed Inspection
  at a time. The only bulk deletion is the full erase below.

This provides a removal action without silently discarding evidence.
Archive is reversible organization, not storage cleanup or server deletion.

## Inspection removal

- DRAFT and SEALED Inspections are both deletable after confirmation.
  Deleting a SEALED one removes it whole; it never reopens or edits it.
- An exit goes together with its comparison tags and visual differences,
  which describe only that exit. Tags of the same Tenancy whose exit Room
  no longer exists go too. Tags that belong to other exits stay.
- An entry is kept while its Tenancy has an exit (`HAS_EXIT`), so an exit
  never loses the Rooms and photos it was compared with. The way out is
  to delete the exit first. `HAS_COMPARISONS` remains as a second guard.
- After its last Inspection the Tenancy is deleted too, unless a
  comparison, a visual difference or a server link still names it. It is
  invisible in the app and would keep its Property undeletable forever.
  A Tenancy that never had an Inspection still blocks its Property.
- Files follow the commit: originals, derivatives, every Report version
  with receipt, copies signed outside the app, timestamp token,
  declarations, package folder and ZIP, and the attached ART/RRT unless
  another Inspection binds the same document. Occurrences stay.

## Occurrence removal

An Occurrence is never sealed and belongs to no Report. It is deletable one by
one after confirmation, together with its photos. It keeps its Property from
being deleted while it exists.

## Locks and interrupted cleanup

- `reportArtifactLock` is taken outside, `localWrite` inside, never the
  reverse: draft writes must not wait for a running PDF.
- Rows commit first. A file that cannot be deleted never turns a finished
  removal into an error and never hides the remaining files. Once started,
  the removal ends even if its screen is gone.
- `OrphanSweep` deletes what stayed behind: originals, derivatives, Report
  artifacts, attachments and covers without an owning row, plus abandoned
  picked and imported copies. It skips files younger than 24 hours, names
  it does not recognize and anything a pending capture still needs.
- The app calls `LocalSession.sweepOrphans` once per start, after pending
  captures are resolved. It does nothing when startup reported a queue
  import error, because some photos may not have a row yet.

## Erasing everything

`EraseEverything.eraseAll` backs `Apagar todos os dados deste celular`.

- Retention: nothing is kept for the user. The screen offers exporting
  first and says that copies already shared are not affected.
- Order: a marker file, then every row of every table in one transaction,
  then every file, then the marker. When the next startup finds the marker
  and no Property, it repeats files, rows and compaction, because deleted
  text may still sit in free pages. When a Property is still there, the
  commit never happened: nothing was erased and the marker is dropped.
- Files: everything under `vault/` except the database file, which is
  emptied and compacted: author profile, preferences, progress, pending
  captures, originals, derivatives, covers, attachments, Reports and
  packages. Also `queue/`, `photos/`, `picked/` and `report-*.pdf` next to
  it, left by the retired server journey.
- The installation signing key is kept. It says nothing about the user,
  and it is the issuer named by copies of old Reports that other people
  hold; new Reports from this phone stay attributable to the same issuer.
  Removing it is only possible by clearing the app data or uninstalling.
- The Google permission is given back first, while the app still knows which
  account it was, for at most 15 seconds. The erase goes on without Google and
  the final message says when it was not told. See
  [Drive export](drive_export.md).
- Then the [optional account](google_sign_in.md) is left: the server is told for at
  most 10 seconds and in any case the saved session, the random id of the phone and
  Google's memory of the choice are erased, also in a build that no longer has
  the account. What cannot be erased makes the erase incomplete. The final
  message says when the server was not told.
- Outside this function: the account itself, which only `Excluir conta` or the
  public page deletes (the question says so while a session is saved), the
  platform cache folder and copies in other apps.
- A file that cannot be deleted raises an error. Never report success
  then; calling again retries only what is left.

## Shared implementation boundary

Implement eligibility/delete/archive/restore in `vault.local`, reached
through `LocalSession`/repository callbacks. UI never sends raw delete SQL
or calls `VaultApi`. Use `vault.local.db` for transactional operations.

Add a local Property visibility field with an explicit forward Room
migration from the current schema (v13 at planning time) and a committed
schema export. Existing Properties migrate as active. Keep this field out
of frozen Manifest payloads and preserve existing hashes and signatures.
Review `LocalVault`, `db/README.md`, `VaultDatabase`,
versioned migrations and platform database builders before assigning a version.

Recheck eligibility inside the same transaction as deletion: a stale UI
count cannot authorize removal after a Tenancy or sync reference appears.
Use existing foreign-key protections, never introduce destructive cascade.
Return explicit missing/blocked/failure results; repeated requests and
double taps are idempotent. Do not turn storage failures into empty lists.

For archive/restore, commit the visibility change before refreshing UI.
For deletion, commit DB removal first, then invalidate navigation/picker
references to that Property. DB and `progress.json` are separate storage:
revalidate restored IDs at startup to recover interruption between them.
Do not clear unrelated Inspection progress. Empty deletion removes only
the Property cover; archive never invokes any file cleanup.

## Confirmation and feedback

- Empty Property: `Excluir imóvel?`, Property name/address, explanation
  that its empty local registration will be deleted, `Cancelar`/`Excluir`.
- Property with history: `Arquivar imóvel?`, explicit preservation of
  vistorias/fotos/relatórios, `Cancelar`/`Arquivar`.
- Show successful feedback only after durable commit. Keep the item and
  dialog context on failure, with an actionable retry message.
- Offer archived filtering and restore after restart, not just a transient
  undo message. Restore uses the same stable Property ID.
- Optional server links stay intact. Copy explains local scope and must
  never imply remote deletion or server confirmation.

## Required regression proof

Test empty deletion, populated deletion rejection, archive/restore after
DB reopen, legacy migration, stale eligibility/concurrent creation,
double taps, injected write failure and stale navigation restoration.
Compare hashes and independently verify a sealed package before/after
archive and restore. Include optional mirror references and ensure
`LOCAL_ONLY` operations require no network.

Also prove: entry blocked by its exit, tags removed with the exit, a
refused delete rolled back with its files intact, removal that outlives
its screen, an erase resumed after a crash, and that the erase covers
every table of the real schema.
