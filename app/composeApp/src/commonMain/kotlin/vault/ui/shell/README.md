# Header, bar, steps and messages

Behavior: [local_navigation_ux.md](../../../../../../../../docs/02-product/local_navigation_ux.md).

- [BackInterceptor.kt](BackInterceptor.kt): Lets a screen with inner steps
  answer Back first, for the arrow and the system gesture alike.
- [Destinations.kt](Destinations.kt): Bottom bar and rail with the three
  destinations.
- [JourneyHeader.kt](JourneyHeader.kt): Where the user is in the four steps.
- [MessageHost.kt](MessageHost.kt): Short messages, above the keyboard and
  above the pinned button.
- [Messenger.kt](Messenger.kt): Short confirmations that survive leaving the
  screen, with an optional undo.
- [StartupScreens.kt](StartupScreens.kt): Same picture as the system launch
  screen.
- [SystemBars.kt](SystemBars.kt): Icon color of the system bars, decided by
  what is drawn behind them: the pine header keeps light icons in both
  appearances.
- [VaultShell.kt](VaultShell.kt): What surrounds a screen.
