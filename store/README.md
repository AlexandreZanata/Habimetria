# Store Texts — Google Play, pt-BR

Source of the public texts for the Android app: local work, plus two optional
functions that use the internet, the
[account](../docs/02-product/optional_account.md) and saving a concluded Report in
the user's own [Google Drive](../docs/02-product/google_drive.md). Nothing here is
published automatically. The compliance checklist is in
[store compliance](../docs/06-roadmap/commercial/store_compliance.md) and the
signed build in [toolchain](../docs/05-mobile/toolchain.md).

The privacy drafts also cover iPhone and iPad. Review and republish the
combined page before configuring the [iOS policy link](../app/iosApp/README.md#before-app-store-distribution).
The local iOS preview provides its privacy explanation in the app.

| File | Use |
|---|---|
| [title.txt](pt-BR/title.txt), [short_description.txt](pt-BR/short_description.txt), [full_description.txt](pt-BR/full_description.txt) | Main store listing |
| [release_notes/1.0.0.txt](pt-BR/release_notes/1.0.0.txt) | Notes of that release, one file per version |
| [privacy_policy.md](pt-BR/privacy_policy.md), [privacy_google.md](pt-BR/privacy_google.md), [privacy_rights.md](pt-BR/privacy_rights.md) | Public web page, opened from the in-app `Privacidade`: one policy in three files, in this order |
| [terms.md](pt-BR/terms.md) | Terms of use |
| [account_deletion.md](pt-BR/account_deletion.md) | Public page to ask for the deletion of the account, required by Play |
| [data_safety.md](pt-BR/data_safety.md) | Answers for the Data safety and App content forms |
| [asset_checklist.md](pt-BR/asset_checklist.md) | Images of the listing: sizes, order and rules; the files are in [images](pt-BR/images/README.md) |
| [reviewer_access.md](reviewer_access.md) | English instructions for the people who review the app at Google Play |
| [play_console.md](play_console.md) | Order of the first release in Play Console |
| [google_drive_setup.md](google_drive_setup.md) | What the owner prepares at Google before the connection works |
| [site/](site/README.md) | Public pages: home, policy, terms and account deletion, built from the texts above |
| [verify_listing.py](verify_listing.py) | `make verify-store`: character limits, forbidden claims, independence notice and official sources |

## Before publishing

The texts below describe the version [with the account](#decision-optional-account-in-the-first-version)
and [with Google Drive](#decision-google-drive-in-the-first-version).

1. **Legal review is required.** The privacy policy and the terms are drafts
   written with the code, not legal advice. The owner put them on the air on
   2026-12-23, while the app has no users; a lawyer must review them for LGPD
   and consumer law before the app is open to the public.
2. Fill every `[PREENCHER: ...]` field. Those of the policy and the terms go
   into `site/owner.json`, which Git ignores because this repository is public;
   the marks stay in the texts and `make site` lists what is missing. The legal
   bases of the account are one of them: the lawyer gives the text, from the
   [proposal](../docs/06-roadmap/commercial/store_compliance.md#legal-questions-of-the-account).
3. Publish the [pages](site/README.md) again whenever one of these texts changes,
   before an app that depends on it reaches anyone. Play requires the policy link in the
   listing **and** inside the app: build with
   `-Pvault.privacyPolicyUrl=https://habimetria.comerc.app.br/privacidade/` and
   `Ajustes > Privacidade` opens it.
4. Confirm the application id, `br.app.comerc.habimetria`, and whether the app
   stays free. Both are hard to undo after the first release; see the toolchain
   document.
5. Follow [play_console.md](play_console.md) up to the internal test: the Google
   Drive connection needs the signing certificates it shows.
6. Prepare the entry with Google and the Google Drive connection with
   [google_drive_setup.md](google_drive_setup.md). The home page, the policy
   and the terms must be public before Google checks the brand.
7. Answer the Data safety form yourself. [data_safety.md](pt-BR/data_safety.md)
   proposes the cautious answer and lists what is left to decide.

## Who publishes

Decided by the owner on 2026-12-23: the company that `comerc.app.br` names. It
already publishes other apps at Google Play, and their public pages show its
legal name, address, phone and e-mail (read on 2026-12-23). Habimetria enters
that same account, so there is no new registration or fee.

- Seen in Play Console on 2026-12-23: it is an `Organization account`, and the
  owner's user may create apps there. So the
  [closed test](https://support.google.com/googleplay/android-developer/answer/14151465)
  with 12 testers, for personal accounts created after 2023-11-13, does not
  apply.
- The same user also has a personal developer account. Choose the company in
  the list shown at sign-in: an app created in the wrong one needs a transfer.
- The legal name, address and phone shown to everyone are those of the account.
  The contact e-mail of the listing is set for each app.
- The publisher in the pages must be the legal name shown there. If the company
  changes its name or address, the order is
  [Dun & Bradstreet first](https://support.google.com/googleplay/android-developer/answer/13634888),
  then the payments profile, `site/owner.json` and the pages. Google may remove
  the apps of an account whose data it can no longer verify.

## Decision: optional account in the first version

Decided by the owner on 2026-12-23: the first version offers the
[account](../docs/02-product/optional_account.md), only with Google and only to
identify the person. The texts say `Hoje a conta só identifica você`: another use
needs new texts and a new question first. The policy, the deletion page, the forms
and the question in the app state the same periods as
[account deletion](../docs/03-architecture/account_deletion.md).

To publish without it, build without the account values and take the account out of
the listing, the policy, the terms, the forms, the reviewer instructions and the
pages, with the deletion page and its link in `site/layout.html`.

## Decision: Google Drive in the first version

Decided by the owner on 2026-12-23: the first version has the function. Google's
API terms do not allow backup of user or app content to the Drive without its
written consent, and we found no answer on whether saving one Report at the
user's request counts. The facts, the risk and what to do if Google objects are
in [google_drive_setup.md](google_drive_setup.md#decision-googles-rule-on-backups).

To publish without it, build with `-Pvault.googleDrive=false` and take Google
Drive out of the listing, the policy, the terms, the forms, the reviewer
instructions and the pages (`site/home.html` and the footer in `site/layout.html`).

## Statements that must stay true

Check each one on the release build that will be uploaded. If one stops being
true, change the texts and the forms first.

| Statement | What makes it true |
|---|---|
| Habimetria receives no Inspection, photo or Report | The account sends only the Google ID token, a random number, the maker and model of the phone and a random identifier; `API_SURFACE=account` has no route that takes a file |
| Without entering the account, nothing reaches Habimetria | `vault.account` talks to the server only from `Conta do Habimetria` or to end a saved session |
| The internet is used only for the account and to save in Google Drive | `INTERNET`, `ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED` in the merged release manifest exist for these two; no library adds another one |
| Nothing goes to Google Drive without a tap on that Report | `DriveExport.save` and `retry` are called only from the panel of the concluded page, in `vault.ui.drive` |
| The app reaches only files it created there, and reads the account e-mail | The single scope `drive.file`; `DriveApi.account` asks only for `user(emailAddress)` |
| The Google authorization is not stored by the app | `state.json` holds no token and no upload address |
| `Desconectar` gives the permission back and leaves the files there | `DriveExport.disconnect`, also called by the full erase |
| The account is optional | Its only entry is in `Ajustes`; no function asks for it |
| The account does not store or recover Inspections | It holds a name, an e-mail, the Google identifier and the sessions |
| `Excluir conta` erases name, e-mail, Google identifier and phones at once | One transaction at the server: [account deletion](../docs/03-architecture/account_deletion.md) |
| Access records end after 6 months, copies after 30 days, unused accounts after 24 months | The server erases the records; the operator keeps the backups no longer than that and schedules `account-delete inactive` |
| Leaving or deleting the account does not disconnect Google Drive | The app never calls `revokeAccess` for the account |
| The server is in Brazil; Cloudflare may handle the traffic elsewhere | Where the account server and its backups run; read the policy again if one moves |
| Location is optional | Requested when photographing; refusal keeps every function |
| The camera app may write a position into the photo, which the Report shows | `readExifGps` and `reportClaimLines` in the shared module |
| No camera permission | The system camera app takes the photo |
| Files leave only by sharing or by saving in Google Drive | System share sheet, one file at a time, or `vault.drive`; both chosen by the user |
| `Abrir PDF` gives the file to the phone's PDF reader | `AndroidDocuments.open`, read access to that file only |
| A received ZIP is deleted after the check | `ReceivedReportCheck`; leftovers are swept on a later start |
| Certificate file and password are not stored; its identity is | `CertificateDraft`, `ReportDeclarations` |
| Uninstalling erases everything on the phone, not the account | Private app storage only; Android backup and device transfer are off |
| `Apagar todos os dados deste celular` exists in `Ajustes > Privacidade` and keeps only the signing key; it leaves the account but does not delete it | `EraseEverything` in the shared module and `PrivacyScreen` |
| A concluded Inspection can be deleted, an entry only after its exit | Deletion with confirmation on the concluded page and in the lists |
| A problem registered after the Inspection can be deleted with its photos | `OccurrenceRemovalRepository`, `Problemas depois da vistoria` |

Never claim legal validity, proof, certification, ABNT conformity or cloud
backup, in texts or images. Never say that photos are safe if the phone is
lost: only what was shared or saved elsewhere survives, and the app does not
bring it back. Write `Google Drive` in full, `Google Drive™` at the first
mention of each public text, with the attribution line where there is room
([brand rules](https://developers.google.com/workspace/drive/api/guides/branding)).
