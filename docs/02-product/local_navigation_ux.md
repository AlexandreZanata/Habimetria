# Local Navigation UX — Product Contract

Where things live and how a person moves between them. The Inspection
journey itself is in [capture flow](capture-flow.md); what happens after
finishing is in [concluded inspection](concluded_inspection.md); words are in
[interface vocabulary](interface_vocabulary.md). Manual acceptance stays
user-owned.

## Global destinations

Three, always in this order: `Vistorias`, `Imóveis`, `Ajustes`.

- `Vistorias` is the start of the app. One primary action, `Nova vistoria`.
  `Em andamento` lists DRAFT Inspections; each card shows address, type,
  progress in words and one button, `Continuar`, that opens the right step.
  `Concluídas` lists SEALED Inspections; each card shows address, type, date
  and one button: `Compartilhar PDF`, or `Gerar PDF` when no READY Report
  exists. A concluded entry without an exit adds `Fazer vistoria de saída`.
  Search appears only above eight rows. Empty state: the pine panel, the
  primary action and `Como funciona` in three steps.
- `Imóveis` lists Properties by address. The Property page is a timeline
  grouped by Tenancy: `Entrada`, `Saída`, `Comparação`, with the next logical
  action as its single primary button. Technical Inspections form their own
  group. The page also holds `Problemas depois da vistoria` (Occurrences),
  cover photo, address and [removal](../03-architecture/local_property_removal.md).
  `Ativos | Arquivados` appears only when an archived Property exists.
- `Ajustes` groups: `Meus dados`; `Aparência` (`Sistema | Claro | Escuro`, initially `Claro`);
  `Cômodos sugeridos` and `Tipos de problema`; [`Google Drive`](google_drive.md);
  `Conferir um relatório recebido`; [`Conta do Habimetria`](optional_account.md);
  `Ajuda`, `Privacidade`, `Sobre`, `Licenças`. The account row exists only in builds
  with the account; the app never asks for a server address.
- On iOS, after deferring location at the first photo, `Privacidade` offers
  `Permitir localização` until the user makes a decision in the system prompt.

A finished Inspection and its Report are one thing to the user, so there is no
Reports destination. Every function it had lives on the concluded page.
Each destination works without signup, API, internet or payment.

## Header, bar and journey chrome

- One 64 dp pine masthead in both themes. Roots show the Habimetria mark and
  title. Detail screens show the Back arrow at the leading edge, then the
  title; no second Back button exists on the screen.
- Compact windows use a bottom bar with three icons and visible labels.
  Medium and expanded windows use a rail with the same three.
- Inside the Inspection journey the bar and the rail are hidden, so there is
  one way forward and one way out. The masthead shows the Property and a text
  action `Sair`; leaving never discards anything already captured.
- Under the masthead the journey shows its steps: `1 Imóvel`, `2 Fotos`,
  `3 Revisão`, `4 Relatório`. Completed steps can be tapped. At large font
  scale the header collapses to `Etapa 2 de 4: Fotos`. The step header
  disappears once the Inspection is concluded.
- One prominent action per screen, pinned to the bottom above the keyboard
  and the gesture area. Its label names what will happen next.

## Back

Back goes up one level; it never replays history.

| Screen | Back goes to |
|---|---|
| Room | Photos (Room list) |
| Photos | `Vistorias`, or the Property page that opened it |
| Review | Photos |
| Report data | The screen that opened it |
| Concluded page | `Vistorias`, or the Property page that opened it |
| Settings detail | `Ajustes` |
| `Imóveis`, `Ajustes` | `Vistorias` |
| `Vistorias` | Leaves the app |

Moving between Rooms or steps replaces the current entry instead of stacking
it. After sealing, every editing entry of that Inspection leaves the stack.
Device Back, swipe and the arrow behave identically.

## State preservation and interruption

- The session, the navigator and running jobs belong to the application
  process, not to one Activity. Rotation, theme changes and a camera app in
  front never reopen the database, move the user or discard typed text.
- Each stack entry keeps its own saveable state: list position, search text,
  form input and expanded sections survive opening another screen and
  returning.
- `NavigationProgress` stores destination, Inspection, Room, Property and the
  journey step outside domain tables. After process death the trail is rebuilt
  from stable IDs and revalidated. Older stored codes keep opening: `home`,
  `inspections` and `reports` all open `Vistorias`.
- Startup runs once per process. A failure shows a full-screen explanation
  with retry and never an empty list that looks like lost data. Missing
  original files are announced on `Vistorias`.
- During sealing and photo saving, duplicate taps are ignored and the busy
  state is visible. PDF generation runs in a process-owned job: the user may
  leave, and completion never moves them.

## Accessibility

- 48 dp minimum targets, 200% text, labeled fields, visible focus and logical
  screen-reader order. Text contrast at least 4.5:1, required non-text
  indicators at least 3:1, in both themes.
- State is never color alone: every status has an icon or text.
- Results of saving, removing and failing are announced. Decorative icons add
  no announcement.

Colors, components and themes: [design system](../05-mobile/design-system.md).
References: [W3C text contrast](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html),
[W3C non-text contrast](https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html),
[Compose accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).
