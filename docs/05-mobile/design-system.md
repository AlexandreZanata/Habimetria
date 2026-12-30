# Design System — Material 3 Tokens and Components (L2)

Normative identity: [brand-identity.md](brand-identity.md). Code lives in
`vault.ui`: `ThemeColors.kt` (Material roles), `brand/HabimetriaColors.kt`
(brand roles), `Theme.kt` (Manrope and shapes), `components/` (building
blocks), `shell/` (header, steps and destinations).

## Color

The base palette is fixed: Pinho `#123D35`, Marfim `#F4F3EE`, Grafite
`#28332F`, Sálvia `#A7B8A7`. The header, bottom bar and feature panel are
Pinho with ivory or white content in both appearances: the brand looks the
same by day and by night, and only the reading surfaces change.

Material's `primary` cannot be both a filled button and readable ink on a
dark card, so the two are separate tokens. Screens read
`MaterialTheme.colorScheme` for text and surfaces and `MaterialTheme.brand`
for the roles below. They never branch on the appearance and never write a
color literal.

| Role | Light | Dark |
|---|---|---|
| `background` | `#F4F3EE` | `#111413` neutral, not green |
| `surface` (cards) | `#FBFAF6` | `#212624` |
| `surfaceVariant` (tiles, notices) | `#E6EAE3` | `#303735` |
| `onSurface` / `onSurfaceVariant` | `#28332F` / `#28332F` | `#F4F3EE` / `#BCC4C0` |
| `primary` (links, focus, progress) | `#123D35` | `#8FCBB8` |
| `brand.action` / `onAction` (filled buttons) | `#123D35` / `#F4F3EE` | `#2F7F68` / white |
| `brand.danger` / `onDanger` | `#9C3B2E` / `#F4F3EE` | `#BE5343` / white |
| `brand.warning` / `warningContainer` | `#7A5200` / `#F6E9CC` | `#E9C27A` / `#43361A` |
| `brand.success` / `successContainer` | `#123D35` / `#E6EAE3` | `#8FCBB8` / `#1F4F44` |
| `brand.title` (screen headings) | `#123D35` | `#F4F3EE` |

Dark surfaces rise in lightness (background, card, floating) instead of
relying on borders. Text pairs meet 4.5:1 and icons, borders of controls
and progress meet 3:1; `ColorContrastTest` checks every pair in both
schemes. The first launch, a full erase and an unreadable preference use
`Claro` even on a dark device. An explicit `Ajustes > Aparência` choice
survives restarts. Only `Sistema` follows changes in the device appearance.
If an erase was interrupted, startup uses `Claro` while checking the database.
It restores the saved appearance before showing the first screen if the
deletion never committed.

## Typography

- **Manrope** is bundled as static 400/500/600/700 weights
  (`composeResources/font`); the system sans is only a fallback.
- Titles use Medium/SemiBold with tight leading; body uses Regular.
- Roles: `displaySmall` 38/42, `headlineMedium` 32/38, `headlineSmall` 24/32, `titleLarge`
  20/28 SemiBold, `titleMedium` 16/24 SemiBold, `bodyLarge` 16/24,
  `bodyMedium` 14/20, `labelLarge` 14/20 Medium.
- Numbers and evidence codes stay tabular where the platform allows.

## Shapes and density

- Rounded scale 4/10/14/20/28 for chips, cards, sheets and the app icon
  language; keep right angles only inside the brand mark.
- 20 dp horizontal screen padding, 12 dp stack spacing, 48 dp minimum
  touch target.
- Cards and buttons use `shape` roles; no per-screen radii.

## Components

One component per purpose, in `vault.ui.components`. A screen that needs a
new look extends the component instead of drawing its own.

- `ScrollScreen` / `ListScreen`: the only content wrappers. Padding, keyboard
  and the pinned `footer` with the screen's single primary action.
- `ScreenHeading`, `SectionTitle`, `BodyText`, `SupportingText`.
- `PrimaryButton` (filled, one per screen) and `SecondaryButton` (surface
  ground, 1 dp border; `destructive` uses the error ink). Both take the
  width they are given. No action is a bare text button, except the one
  inside a `Notice`. `FieldButton` is the only one that keeps its own width:
  a short answer inside a text field, such as `S/N`.
- `ButtonPair` for two actions about the same thing, in dialogs, sheets,
  cards and pinned footers: half of the width each inside the margins, 8 dp
  apart, same height. The main action is on the right. A label stays on one
  line; when one does not fit its half (long Room name, large font), both
  take the whole width with the main action on top. Labels are written to
  fit at 360 dp and 1.0x font scale; Room names are the exception.
- `GoogleButton` (`vault.ui.account`) is the one exception to the rules above:
  Google's [brand rules](https://developers.google.com/identity/branding-guidelines)
  fix its colors in both appearances and the colored `G`. Its font is the sans of
  the phone, not theirs: see [optional account](../02-product/optional_account.md#words).
  Nothing else may copy it or write a color literal.
- `PanelCard`, `RowsCard` with `ActionRow` and `RowDivider`, `FeaturedPanel`
  (at most one per screen).
- `VaultTextField` with helper and error under the field, `DateField`,
  `ChoiceField`, `SwitchRow`, `CheckRow`, `ChoiceChip`.
- `Notice` (information, warning, success, error) and `ErrorNotice` with
  retry. Text and icon carry the meaning; color only reinforces it.
- `ConfirmDialog` for deletion and finishing; `VaultSheet` for short choices.
- `Badge` and `ConcludedBadge`; `BusyStatus` and `VaultProgress`.
- `StoredPhoto` and `FilePhoto`: read and decode away from the main thread,
  apply the user's rotation, and show a named placeholder when a file is gone.
- `Messenger`: short confirmations that survive leaving a screen, with undo.
- `HabimetriaMark` and the [architectural elevation](home_artwork.md).

## Loading states

- Keep the shell and available content in place. Skeletons appear only
  in sections awaiting data, after a 150 ms threshold, and clear when
  the read completes, fails, or returns an empty result.
- Match the loaded layout's card shapes, spacing, and media and control
  dimensions, and share one animation phase across each loading group.
- Expose one accessible loading indicator per group. Placeholders are
  decorative and have no actions. Keep progress indicators for operations
  the user started, such as saving, exporting, and uploading.

## Adaptive shell

- `VaultShell` owns the header (back arrow at the leading edge, title,
  `Sair` inside a journey), the four-step header, the three destinations
  and the message host. Which of them appear is defined in
  [local navigation](../02-product/local_navigation_ux.md).
- Destinations are a bottom bar on compact windows and a rail on wider
  ones, and are hidden inside the journey. The rail runs to the bottom
  edge, behind the system navigation bar.
- Breakpoints live in shared `vault.nav` (`windowClassFor`,
  `maxContentWidthDp`, `roomsColumns`, `useSideBySide`) so Android,
  iOS, tablets, foldables and multi-window behave identically.
- Content width is capped on medium/expanded windows. Dialogs and sheets
  take 94% of the available width up to 600 dp. The photo viewer uses the
  full screen.
- Above 1.3x font scale the step header becomes one sentence. The three
  labels of the bottom bar stop growing at 1.5x, so no word breaks in two;
  everything else follows the system scale without a limit.
- System bar icons follow what is drawn behind them (`SystemBarsEffect`).

## Rules

- pt-BR text lives in `Strings` or in the feature's own `*Strings.kt`; no
  user-facing literal inline. Words follow the
  [interface vocabulary](../02-product/interface_vocabulary.md).
- Minimum touch target 48 dp; images carry content descriptions;
  form screens stay usable with keyboard open and large text.
- Never encode state by color alone; pair with text or icon.
- What the user typed survives rotation, Back and process death.
