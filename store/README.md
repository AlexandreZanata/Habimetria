# Store Texts — Google Play, pt-BR

Source of the public texts for the local-only Android app. Nothing here is
published automatically. The compliance checklist is in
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
| [verify_listing.py](verify_listing.py) | `make verify-store`: character limits and forbidden claims |

## Before publishing

1. **Legal review is required.** The privacy policy and the terms are drafts
   written with the code, not legal advice. A lawyer must review them for LGPD
   and consumer law before they are published.
2. Fill every `[PREENCHER: ...]` field: publisher name, contact, effective
   date, public address of the pages and jurisdiction. `make verify-store`
   counts what is left. Fill them in the published copy: this repository is
   public, so personal identifiers should not be committed here.
3. Host both pages on an ordinary public web page (not a PDF, no login). Play
   requires the policy link in the listing **and** inside the app: build with
   `-Pvault.privacyPolicyUrl=https://...` and `Ajustes > Privacidade` opens it.
4. Decide the application id and whether the app stays free. Both are hard to
   undo after the first release; see the toolchain document.

## Statements that must stay true

Check each one on the release build that will be uploaded. If one stops being
true, change the texts and the forms first.

| Statement | What makes it true |
|---|---|
| No internet permission, nothing is sent | No `INTERNET` in the merged release manifest |
| No account | `HostedService.ORIGIN` is null, so no entry point exists |
| Location is optional | Requested when photographing; refusal keeps every function |
| The camera app may write a position into the photo, which the Report shows | `readExifGps` and `reportClaimLines` in the shared module |
| No camera permission | The system camera app takes the photo |
| Files leave only by sharing | System share sheet, one file at a time, chosen by the user |
| `Abrir PDF` gives the file to the phone's PDF reader | `AndroidDocuments.open`, read access to that file only |
| A received ZIP is deleted after the check | `ReceivedReportCheck`; leftovers are swept on a later start |
| Certificate file and password are not stored; its identity is | `CertificateDraft`, `ReportDeclarations` |
| Uninstalling erases everything | Private app storage only; backup and device transfer are off |
| `Apagar todos os dados deste celular` exists in `Ajustes > Privacidade` and keeps only the signing key | `EraseEverything` in the shared module and `PrivacyScreen` |
| A concluded Inspection can be deleted, an entry only after its exit | Deletion with confirmation on the concluded page and in the lists |
| A problem registered after the Inspection can be deleted with its photos | `OccurrenceRemovalRepository`, `Problemas depois da vistoria` |

Never claim legal validity, proof, certification, ABNT conformity or cloud
backup, in texts or images.
