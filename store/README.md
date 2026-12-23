# Store Texts — Google Play, pt-BR

Source of the public texts for the Android app: local work, plus one optional
function that uses the internet, saving a concluded Report in the user's own
[Google Drive](../docs/02-product/google_drive.md). Nothing here is published
automatically. The compliance checklist is in
[store compliance](../docs/06-roadmap/commercial/store_compliance.md) and the
signed build in [toolchain](../docs/05-mobile/toolchain.md).

| File | Use |
|---|---|
| [title.txt](pt-BR/title.txt), [short_description.txt](pt-BR/short_description.txt), [full_description.txt](pt-BR/full_description.txt) | Main store listing |
| [release_notes/1.0.0.txt](pt-BR/release_notes/1.0.0.txt) | Notes of that release, one file per version |
| [privacy_policy.md](pt-BR/privacy_policy.md) | Public web page, opened from the in-app `Privacidade` |
| [terms.md](pt-BR/terms.md) | Terms of use |
| [data_safety.md](pt-BR/data_safety.md) | Answers for the Data safety and App content forms |
| [asset_checklist.md](pt-BR/asset_checklist.md) | Images still to be made, with sizes |
| [reviewer_access.md](reviewer_access.md) | English instructions for the people who review the app at Google Play |
| [google_drive_setup.md](google_drive_setup.md) | What the owner prepares at Google before the connection works |
| [site/](site/README.md) | Public pages: home, policy and terms, built from the texts above |
| [verify_listing.py](verify_listing.py) | `make verify-store`: character limits and forbidden claims |

## Before publishing

Settle the two open decisions below first. Who publishes goes into the policy
and the terms; the answer on Google Drive changes them and the home page. Both
come before the legal review.

1. **Legal review is required.** The privacy policy and the terms are drafts
   written with the code, not legal advice. A lawyer must review them for LGPD
   and consumer law before they are published.
2. Fill every `[PREENCHER: ...]` field. Those of the policy and the terms go
   into `site/owner.json`, which Git ignores because this repository is public;
   the marks stay in the texts and `make site` lists what is missing.
3. Publish the [pages](site/README.md). Play requires the policy link in the
   listing **and** inside the app: build with
   `-Pvault.privacyPolicyUrl=https://habimetria.comerc.app.br/privacidade/` and
   `Ajustes > Privacidade` opens it.
4. Confirm the application id, `br.app.comerc.habimetria`, and whether the app
   stays free. Both are hard to undo after the first release; see the toolchain
   document.
5. Open the Play Console account and create the app in it: the Google Drive
   connection needs its signing certificates.
6. Prepare the Google Drive connection with
   [google_drive_setup.md](google_drive_setup.md). The home page, the policy
   and the terms must be public before Google checks the brand.
7. Answer the Data safety form yourself. [data_safety.md](pt-BR/data_safety.md)
   proposes the cautious answer and lists what is left to decide.

## Open decision: who publishes

The pages and the application id use `comerc.app.br`, so the publisher should be
who that site names. What changes at Google Play, read on 2026-12-23:

| | Organization account | Personal account |
|---|---|---|
| [Needs](https://support.google.com/googleplay/android-developer/answer/13628312) | D-U-N-S number (free, up to 30 days), documents and a website | Identity of the person |
| [Before production](https://support.google.com/googleplay/android-developer/answer/14151465) | The page asks for no closed test | Accounts created after 2023-11-13: closed test with 12 testers for 14 days in a row |
| Shown to everyone | Legal name, address, D-U-N-S number, e-mail and phone | Legal name, country and e-mail; the full address too when the app sells something |

Google may ask to verify the
[website](https://support.google.com/googleplay/android-developer/answer/13205715).
It uses Search Console, as the Google Drive connection does; with one Google
account that owns both it is approved at once.

## Open decision: Google's rule on backups

Google's API terms do not allow backup of user or app content to the Drive
without its written consent, and we found no answer on whether saving one
Report at the user's request counts. Publishing with the function carries that
risk. The owner decides before the legal review: the facts and the options are
in [google_drive_setup.md](google_drive_setup.md#open-decision-googles-rule-on-backups).

To publish without it, build with `-Pvault.googleDrive=false` and take Google
Drive out of the listing, the policy, the terms, the forms, the reviewer
instructions and the pages (`site/home.html` and the footer in `site/layout.html`).

## Statements that must stay true

Check each one on the release build that will be uploaded. If one stops being
true, change the texts and the forms first.

| Statement | What makes it true |
|---|---|
| Habimetria receives nothing | `HostedService.ORIGIN` is null; the only network code in use is `vault.drive`, which talks to Google |
| The internet is used only to save in Google Drive | `INTERNET`, `ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED` come only from `src/androidDrive/AndroidManifest.xml`; no library adds another one to the merged release manifest |
| Nothing goes to Google Drive without a tap on that Report | `DriveExport.save` and `retry` are called only from the panel of the concluded page, in `vault.ui.drive` |
| The app reaches only files it created there, and reads the account e-mail | The single scope `drive.file`; `DriveApi.account` asks only for `user(emailAddress)` |
| The Google authorization is not stored by the app | `state.json` holds no token and no upload address |
| `Desconectar` gives the permission back and leaves the files there | `DriveExport.disconnect`, also called by the full erase |
| No Habimetria account | `HostedService.ORIGIN` is null, so no entry point exists |
| Location is optional | Requested when photographing; refusal keeps every function |
| The camera app may write a position into the photo, which the Report shows | `readExifGps` and `reportClaimLines` in the shared module |
| No camera permission | The system camera app takes the photo |
| Files leave only by sharing or by saving in Google Drive | System share sheet, one file at a time, or `vault.drive`; both chosen by the user |
| `Abrir PDF` gives the file to the phone's PDF reader | `AndroidDocuments.open`, read access to that file only |
| A received ZIP is deleted after the check | `ReceivedReportCheck`; leftovers are swept on a later start |
| Certificate file and password are not stored; its identity is | `CertificateDraft`, `ReportDeclarations` |
| Uninstalling erases everything on the phone | Private app storage only; Android backup and device transfer are off |
| `Apagar todos os dados deste celular` exists in `Ajustes > Privacidade` and keeps only the signing key | `EraseEverything` in the shared module and `PrivacyScreen` |
| A concluded Inspection can be deleted, an entry only after its exit | Deletion with confirmation on the concluded page and in the lists |
| A problem registered after the Inspection can be deleted with its photos | `OccurrenceRemovalRepository`, `Problemas depois da vistoria` |

Never claim legal validity, proof, certification, ABNT conformity or cloud
backup, in texts or images. Never say that photos are safe if the phone is
lost: only what was shared or saved elsewhere survives, and the app does not
bring it back. Write `Google Drive` in full, `Google Drive™` at the first
mention of each public text, with the attribution line where there is room
([brand rules](https://developers.google.com/workspace/drive/api/guides/branding)).
