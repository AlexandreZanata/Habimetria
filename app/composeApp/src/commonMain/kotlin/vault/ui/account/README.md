# Optional account

Behavior: [optional_account.md](../../../../../../../../docs/02-product/optional_account.md).
Protocol: [google_sign_in.md](../../../../../../../../docs/03-architecture/google_sign_in.md)
and [account_deletion.md](../../../../../../../../docs/03-architecture/account_deletion.md).

`Ajustes` > `Conta do Habimetria`. It only identifies the person: no Inspection
goes through here. Null in builds without the account configuration.

State, which lives as long as the process:

- [OptionalAccount.kt](OptionalAccount.kt): The account this build offers.
- [AccountPages.kt](AccountPages.kt): Public pages of the same service.
- [AccountState.kt](AccountState.kt): What the screen shows and does.
- [AccountPhase.kt](AccountPhase.kt): Which screen it is and what is being done.
- [AccountNews.kt](AccountNews.kt): How the last thing asked ended, in words.
- [VisitNews.kt](VisitNews.kt): To which opening of the screen that is said.
- [AccountTraces.kt](AccountTraces.kt): What the account leaves on the phone, for
  the full erase, also in builds without the account.
- [AccountOffer.kt](AccountOffer.kt): Whether other screens mention the account.

Screens:

- [AccountScreen.kt](AccountScreen.kt): Chooses the page and shows what runs.
- [EntryPage.kt](EntryPage.kt): Out, or session ended.
- [InsidePage.kt](InsidePage.kt): In, with or without network.
- [AccountPhones.kt](AccountPhones.kt): The phones where the person entered.
- [DeleteAccountDialog.kt](DeleteAccountDialog.kt): The question of
  `Excluir conta`.
- [DeletionUnknownPage.kt](DeletionUnknownPage.kt): A deletion without an answer.
- [UnreadablePage.kt](UnreadablePage.kt): A saved access that does not open.
- [ForgetAccess.kt](ForgetAccess.kt): Erases the saved access without the server.
- [AccountLinks.kt](AccountLinks.kt): Links to the public pages.
- [GoogleButton.kt](GoogleButton.kt), [GoogleMark.kt](GoogleMark.kt): Google's
  button, by Google's brand rules.

Text: [AccountStrings.kt](AccountStrings.kt) (in), [EntryStrings.kt](EntryStrings.kt)
(out) and [DeletionStrings.kt](DeletionStrings.kt).
