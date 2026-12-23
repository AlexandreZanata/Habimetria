# Capture Flow — The Four-Step Inspection Journey

One question per screen, one primary action per screen. Everything works
without account, payment or network. Capture mechanics are in
[capture UX](../05-mobile/capture-ux.md).

## Step 1 — `Imóvel`

Nothing is written until the last answer. Property, Tenancy, Inspection and
Rooms are then created in one transaction, so Back costs nothing and no
partial rows appear.

1. `Que vistoria é esta?` Three choices, none preselected, each with one line
   that states its consequence:
   - `Entrada no imóvel` (`kind = entry`)
   - `Saída do imóvel` (`kind = exit`)
   - `Vistoria técnica` (`kind = technical`): for architects and engineers;
     says up front that an ART/RRT PDF is required to finish and that it has
     no exit or comparison.
2. `Qual é o imóvel?` Existing active Properties first, then `Outro endereço`
   with an empty form (street, number, optional complement, neighborhood,
   optional city and state). An address is never prefilled from another job.
   A matching active Property triggers `Este endereço já está cadastrado`.
   Choosing a Property that has a concluded entry and no exit asks whether
   this is the exit.
   For `Saída`, this question lists one row per Tenancy with a SEALED entry
   and no exit, with the entry date. The last option is
   `Minha vistoria de entrada não está neste celular`, which records a
   standalone exit without comparison.
3. `Quais cômodos o imóvel tem?` Tap to add from suggestions (the user's own
   list from `Ajustes`, or the built-in one). A tapped suggestion then offers
   the next number (`Quarto 1`, `Quarto 2`). Nothing is preselected and no
   Room is created automatically; every label stays editable and
   `Outro cômodo` accepts any name. A linked exit copies the entry's Rooms
   and skips this question.

A Property page, a card or a menu that starts an Inspection enters this same
flow with the answers it already knows.

While the Inspection is a DRAFT, step 1 can be reopened from the header. It
shows the Property and the kind, corrects an entry to technical and back, and
edits the Rooms. It never changes the Property of an Inspection.

## Step 2 — `Fotos`

- The hub lists Rooms with progress in words (`Nenhuma foto ainda`,
  `Faltam piso e teto`, `Pronto`). The pinned button names the next action:
  `Fotografar Sala`, `Continuar em Cozinha` or `Revisar vistoria`.
- Inside a Room there is one checklist of five suggested shots: overview,
  walls, openings, floor, ceiling. The pinned button takes the next missing
  shot and moves on after it is saved. A finished row shows its count and
  offers another photo. `Não tem aqui` marks a category as not applicable
  (`Não tem neste cômodo`) and can be undone.
- `Foto de problema` is always available: camera first, then the
  problem type. It records a Finding with its own photo, without a shot
  category, so it never counts as coverage. A Finding can also be added to
  any existing photo.
- In a linked exit, each row shows the entry photo of the same category, and
  after the new photo asks what changed: `Sem mudança`, `Desgaste de uso` or
  `Mudou` (`no_change | wear | changed`), none preselected.
- Suggested shots are never mandatory. Photos can be viewed, rotated for
  display and deleted, always with confirmation before deletion.
- Deleting the last exit photo of a category also clears its change answer.
- A Room with photos is emptied before it can be removed; the message says how
  many photos it has and opens it.

Coverage counts distinct applicable categories, never photo count.

## Step 3 — `Revisão`

Shows what is missing, what was recorded and what will be printed: gaps by
Room, Findings with edit and remove, changes since the entry, and report
data. Gaps warn and never block. The pinned button is:

- disabled with an explanation while there is no photo;
- `Completar dados (N)` while [required report data](report_data.md) is
  missing, opening the exact fields;
- `Finalizar vistoria` otherwise.

One confirmation then lists address, responsible person, date, photos and
problems as they will be printed, and explains in plain words that photos,
Rooms, Findings and data can no longer be changed. It introduces the word
`lacre` once. Confirming seals the Inspection (SEALED, terminal).

Finishing is refused, always with the reason and a way to the fix, when a
photo file is missing or damaged, when the Inspection is larger than
[one package](../03-architecture/local_validation_architecture.md) can carry,
when the phone has no space for the Report, or when a write failed.

## Step 4 — `Relatório`

The PDF is generated right after sealing by a process-owned job, once.
Sealing and generation are separate results: a PDF failure is shown as
`Vistoria concluída. Falta gerar o PDF.` with a retry, never as a failed
Inspection. `Compartilhar PDF` is the primary action. The rest is in
[concluded inspection](concluded_inspection.md).

## Finding input

- Photo and type are required; the note is optional. No type is preselected.
- Types: stain | scratch | crack | broken | moisture | hole | other, plus the
  user's own. A type already used by any Inspection is hidden instead of
  deleted, so old records keep their name.
- Findings can be edited and removed while DRAFT.

## Entry, exit and comparison

- One Tenancy owns one entry and one exit. Starting an exit copies the
  entry's Rooms and reuses participants, contract and city.
- The comparison shows entry and exit photos of the same Room and category,
  full screen, side by side or overlaid, with a filter for what changed.
  Tags stay in the app and enter no document. The app never assigns
  liability and never claims to analyze images.

## API-dependent flow (optional integration)

The server path keeps its own order: start, address, Room template, guided
checklist, review, magic link, seal, share. It is not part of the local
product and has no entry point in local-only builds.
