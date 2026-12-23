# Interface

One package per screen group, each with its own README and its own `*Strings`.
Screens read `LocalSession` repositories through `AppContainer`; they never
call `VaultApi`. Platform adapters live in `androidMain` and `iosMain`.

## Packages

- [home/](home/README.md): `Vistorias`, the start of the app
- [inspection/](inspection/README.md): pieces that several screens share about one Inspection
- [start/](start/README.md): step 1, `Imóvel`
- [photos/](photos/README.md): step 2, `Fotos`
- [review/](review/README.md): step 3, `Revisão`
- [data/](data/README.md): report data and `Meus dados`
- [concluded/](concluded/README.md): step 4 and the concluded Inspection
- [drive/](drive/README.md): saving a Report in the user's Google Drive
- [compare/](compare/README.md): entry beside exit
- [property/](property/README.md): `Imóveis` and later problems
- [settings/](settings/README.md): `Ajustes`
- [verify/](verify/README.md): checking a Report
- [account/](account/README.md): optional hosted account
- [shell/](shell/README.md): Header, bar, steps and messages
- [capture/](capture/README.md): camera and location
- [components/](components/README.md): shared pieces of every screen
- [brand/](brand/README.md): Habimetria mark, drawing and colors
- [files/](files/README.md): system file picker

## Shared by all

- [App.kt](App.kt): Root of the interface.
- [AppContainer.kt](AppContainer.kt): Everything that must outlive a screen:
  the database session, where the user is, the photo being taken and the PDF
  being written.
- [AppNavigation.kt](AppNavigation.kt): One shell around the visible route.
- [AppStartup.kt](AppStartup.kt): Opens the app once per process and tells
  what the user should know.
- [HostedService.kt](HostedService.kt): HTTPS origin of the optional hosted
  service.
- [ImageDecoder.kt](ImageDecoder.kt): Reads an image file at screen size,
  upright.
- [RouteContent.kt](RouteContent.kt): The only place that maps a route to its
  screen.
- [Strings.kt](Strings.kt): pt-BR text shared by more than one screen; each
  feature keeps its own strings beside it.
- [Theme.kt](Theme.kt): Light and dark theme, typography and shapes.
- [ThemeColors.kt](ThemeColors.kt): Material roles for both themes.
- [UiErrors.kt](UiErrors.kt): The one place where failures become words.

Sharing finished files: [../documents/PlatformDocuments.kt](../documents/PlatformDocuments.kt).
Tests: [../../../../commonTest/kotlin/vault/ui/README.md](../../../../commonTest/kotlin/vault/ui/README.md).
