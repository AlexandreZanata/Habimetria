# Report Data — What Is Asked, When, and What Is Remembered

Fields belong to `ReportDetails` (see [domain model](../03-architecture/domain-model.md)).
Their stored shape never changes for presentation reasons: it is part of the
signed Manifest. Authorship rules:
[report authorship contract](../05-mobile/report_authorship_contract.md).

## Behavior

- A full screen, reachable from Photos and Review, never blocking capture.
  While something is missing, its pinned button is `Ir para o que falta (N)`.
- Everything is saved as it is typed. An invalid value (incomplete CPF,
  e-mail) shows its message under the field, is not stored, and never
  discards the other fields. Leaving with one pending says which.
- `ReportDetails.issues(kind)` names every missing or invalid field in form
  order. Review lists them; tapping one opens the form at that field. The
  keyboard opens only when the answer has to be typed: a field with ready
  answers, a choice, a file or a declaration is shown without it.
  `validate(kind)` stays the authority for sealing.
- Dates use a date picker and are stored as `YYYY-MM-DD`; state is a list.
- A CPF is stored and printed with its punctuation. On screen it is covered
  except for its last two digits. Refused text stays visible until corrected,
  while the last valid value remains stored.

## Rental (`entry`, `exit`)

Nothing is mandatory. Shown first: inspection date, the user's name and
relation to the Property, who else takes part, city and state. Under
`Mais campos`: contract, company, profession, contact and CPF, general
remarks, areas without access, photo size. A stored value in any other field
appears under `Outros campos preenchidos`, so nothing unseen is ever sealed.

## Technical (`technical`)

Sections, each showing `Completo` or `Faltam N`: service, responsible
professional, ART/RRT, scope and method, analysis and conclusions,
references, PDF appearance and, last, the professional's declarations.
Until the council is chosen the texts say `ART/RRT`; then they name the one
that applies. The consultation source and date are shown together behind one
switch.
Suggested text is inserted only by an explicit tap. Analysis and conclusions
are never generated.

## Declarations follow what they declare

Changing the ART/RRT file, its number or the council clears the registered
responsibility acknowledgement. Changing council, state, registration or
scope clears the attribution acknowledgement. Changing scope, standards,
references or place clears the applicability acknowledgement. Changing any
printed field clears the author acknowledgement. The form then asks to
confirm again.

## `Meus dados`

Device-local author defaults in a private file: name, title, company,
council group, contact and, for technical use, standard texts for methods,
limitations, references and standards. They are never part of a Manifest,
never synchronized and never applied to an existing Inspection silently.

- Applied once, when an Inspection is created, and only to blank fields.
  The council group is applied only as a whole.
- Technical Inspections always use them. Rental Inspections use only name,
  company and contact, and only when the user turned that on.
- CPF is stored only after its own switch. It is never shown in full by
  default.
- Never stored or prefilled: acknowledgements, ART/RRT number and file,
  purpose, scope, analysis, conclusions, recommendations, summary and
  participants.
- `Apagar meus dados` removes the file.
- When a technical draft is corrected to `Entrada`, defaults that a rental
  would not have received (CPF included) leave it again. Text the user wrote
  or changed stays.

City and state are reused only from the latest Inspection of the same
Property.
