# KMP Layout — Feature-first, Shared Logic

```text
app/
  shared/src/commonMain/kotlin/vault/
    local/                       # offline core: vault, journey, seal, PDF, verify
    local/db/                    # Room entities, DAOs, migrations
    nav/                         # routes, navigator, restore after restart
    pdf/                         # platform-neutral page plan
    drive/                       # saving a Report in the user's Google Drive
    account/                     # optional account: sessions, no Inspection data
    api/, queue/, sync/          # optional hosted adapters, no local entry point
  composeApp/src/commonMain/kotlin/vault/
    documents/                   # open and share finished files
    ui/                          # see vault/ui/README.md
      components/, shell/, brand/
      home/, start/, photos/, review/, data/, concluded/, compare/
      drive/, property/, settings/, verify/, account/, capture/, files/
  composeApp/src/androidMain/    # Application, Activity, camera, picker, renderer, Google
  composeApp/src/iosMain/        # view controller, camera, picker, renderer, Google, Drive
  iosApp/                        # Xcode project, UIKit host, native screens and OS jobs
```

Rules: all business rules in `shared`. Platform code only for camera, storage,
documents, drawing, system consent and jobs. UI: Compose Multiplatform, one question per screen.
Local screens call repositories of `LocalSession` through `AppContainer`;
they never call `VaultApi`. No screen of the local product uses the hosted
adapters. The network is used only to save a Report in the user's Google Drive
([drive export](../03-architecture/drive_export.md)) and for the optional account
([Google sign-in](../03-architecture/google_sign_in.md)); an Android build without
both has no network permission.

## Lifetimes

- `AppContainer` is one per process (`HabimetriaApp` on Android,
  [`IosAppHost`](ios_compatibility.md) on iOS). It owns the
  database session, the navigator, startup, the capture in progress and PDF
  jobs. A recreated Activity only lends it new launchers.
- `OptionalAccount` belongs to `AppContainer` too, null in builds
  without the account. An entry, a sign-out or a deletion runs in the process and
  the screen only shows it, so a rotation neither stops nor loses it.
- `AppStartup` checks stored data, recovers an interrupted photo and restores
  the place before the first screen is shown. A failure is shown with a retry.
- Each entry of the navigation stack keeps its own saved state.

Planned native store and hosted-service features use injected
use cases/adapters through AppContainer; see
[subscription experience](subscription_experience.md). All local use cases
remain free and independent of those adapters.

## Local-first (L0 authority)

- Shared repositories/use cases own validation, coverage, snapshot,
  canonical serialization, verification and the PDF layout contract.
- UI never calls `VaultApi` directly. API repositories stay optional
  and explicitly configured; local mode disables network workers.
- Persistence is transactional SQLite plus durable private files.
  Storage completion and server confirmation are separate indicators.
- Checklist coverage uses distinct applicable categories
  (overview/walls/openings/floor/ceiling), never photo count.
