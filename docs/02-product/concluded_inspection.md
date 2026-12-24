# Concluded Inspection — One Page for the Result

A SEALED Inspection has one address in the app. It replaces the former
read-only review, seal and PDF screens. SEALED stays terminal in every mode.

## Content, in order

1. Type, address, conclusion date (device clock) and the `Concluída` badge
   with a lock icon.
2. The Report: generating with page progress, ready, or not generated.
   - Ready: `Compartilhar PDF` (primary) and `Abrir PDF`.
   - Not generated: `Vistoria concluída. Falta gerar o PDF.` and `Gerar PDF`.
   - The newest READY version is used everywhere, verified before every
     share. A cancelled or failed version never hides a valid one.
3. Keep a copy: Inspections stay on this phone and the PDF should be kept
   somewhere else too. The panel saves this Report in the user's
   [Google Drive](google_drive.md) and says where that copy stands.
4. Next steps: `Fazer vistoria de saída` for an entry without an exit,
   `Comparar entrada e saída` for a linked exit, `Registrar novo problema`.
5. `Ver fotos e problemas`, read-only.
6. Technical Inspections add `Compartilhar ART/RRT` and
   `Assinar o PDF fora do app` at this level.
7. `Opções avançadas`, collapsed: package for verification (ZIP),
   declarations, verification on this device, generate the PDF again, older
   versions, technical details, delete the Report file.
8. `Excluir vistoria`, with confirmation.

## Sharing

- Shared files have readable names made of the type, address and date. The
  copy has the same bytes and digest as the stored Report.
- Sharing records no agreement. The page says so once, in small print.
- The ZIP is described by its purpose (someone will verify integrity) and
  states that it carries the complete supplied personal data.

## Problems noticed later

`Registrar novo problema` creates an Occurrence on the Property. The screen
says that the concluded Inspection does not change and that the record is
separate and not part of the finished PDF. Occurrences can be viewed on the
Property page with their photos. They are the user's own notes, never sealed:
each can be deleted with its photos after a confirmation.

## Deletion

- Deleting the PDF file says exactly what goes: the PDF, its receipt and its
  declarations. The Inspection and its photos stay.
- Deleting an exit also deletes its comparison tags. An entry whose exit
  exists is kept until the exit is deleted, and the message says so.
