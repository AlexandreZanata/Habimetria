# Play Console — First Release

How Habimetria enters the Google Play account of the
[publisher](README.md#who-publishes). That account holds other published apps:
**read the app name at the top of the page before every click**. Whoever does
the steps, the owner says yes to each one marked **owner**.

Menu names were read on 2026-12-23 and may differ a little.

## Before opening the Console

- [x] [Public pages](site/README.md) on the air. Their legal review comes before
      the app is open to the public.
- [x] The pages published again with the [optional account](README.md#decision-optional-account-in-the-first-version):
      policy, terms and `https://habimetria.comerc.app.br/excluir-conta/`.
- [x] The [account server](../infra/account/README.md) on the air since 2026-12-23.
      Without it nobody can enter, and neither can the reviewers.
- [x] [Google Drive](README.md#decision-google-drive-in-the-first-version) goes in the first version. Its
      [setup](google_drive_setup.md) is ready before users receive the app.
- [x] **owner** Upload key created on 2026-12-23:
      [toolchain](../docs/05-mobile/toolchain.md#upload-key).
- [ ] **owner** Copies of the key and of its password kept off that computer.
- [x] Signed bundle, `1.0.0 (4)`, with the policy address, the account server and Google's id: the
      complete command is in
      [optional account](../docs/05-mobile/toolchain.md#optional-account), and a signed
      bundle without one of them stops. The one built before the account, `1.0.0 (3)`,
      never goes to the store.
- [x] [Images](pt-BR/asset_checklist.md) ready.

## 1. Create the app — owner

Done on 2026-12-23, as below. The form also asked for the package name,
`br.app.comerc.habimetria`, and Google turned on its automatic protection: a copy
installed outside Google Play asks the person to download it from there.

Check that the page says `Organization account` and the company name.
`All apps` > `Create app`: name from [title.txt](pt-BR/title.txt), default
language `Português (Brasil)`, `App`, `Free`. The form asks to accept the
developer policies and the United States export laws; the owner accepts them. A
free app can never become a paid one, but it can sell something inside later.

## 2. Internal test

`Test and release` > `Testing` > `Internal testing`: up to 100 people by e-mail,
no long review. The first bundle fixes `br.app.comerc.habimetria` forever.

1. Upload the `.aab` and accept Google Play App Signing.
2. Copy the notes from [release_notes](pt-BR/release_notes/1.0.0.txt).
3. `App integrity` > `App signing`: copy **every** SHA-1 shown there. Google may
   sign with more than one key, and each one needs its own Android client in the
   [Google Drive setup](google_drive_setup.md); a missing one breaks the entry
   and the connection only for some phones.
4. Install from the test link on a real phone and do the whole journey, with
   the account, its deletion and the Google Drive connection too.

## 3. Forms

| Place | Source |
|---|---|
| `App content`, `Data safety`, content rating | [data_safety.md](pt-BR/data_safety.md) — **owner** answers |
| Account creation and `Data deletion`, inside `Data safety` | The same file: entry with Google and the address of the [deletion page](pt-BR/account_deletion.md). Google opens that address, so publish it first |
| `Sign-in details` | [reviewer_access.md](reviewer_access.md); **owner** types the Google account of the review |
| `Store settings`: category, contact e-mail, website | `https://habimetria.comerc.app.br/` and the e-mail of `site/owner.json` |
| `Main store listing` | [title](pt-BR/title.txt), [short](pt-BR/short_description.txt) and [full](pt-BR/full_description.txt) description, [images](pt-BR/asset_checklist.md) and the question about AI, answered there |

The contact details of `Store settings` go public at once, without a review.

## 4. Production — owner

The first release, `1.0.0 (4)`, was sent for review on 2026-12-24, with every form of
section 3. The forms open in this order: `Sign-in details`, `Target audience`,
`Data safety`. The owner asked for production directly, without the internal test, so
the steps of a real phone in section 2 are still to be done.

1. `Production` > `Countries`: Brazil. The texts and the law cited are Brazilian.
2. Reuse the bundle that passed the internal test, never a new build.
3. `Publishing overview`: `Managed publishing` is off by decision of the owner, so an
   approved version goes public at once. Turn it on for a version that must wait for
   a click. Read the list of pending changes; it must hold only Habimetria.
4. Send for review. Sending anything else meanwhile starts the review again.
5. After the publication, open the public page, install from it, and set
   `play_url` in `site/owner.json` to show the download button.

A later version needs a higher `vault.versionCode`, even after a rejected upload.

## Review of the full description

On 2026-12-27 Play rejected the full description under its
[policy for government information](https://support.google.com/googleplay/android-developer/answer/9514050).
The [pt-BR listing](pt-BR/full_description.txt) opens with a notice that the app is
independent. Its sources cover the council documents that the user attaches and
the services described in the external signing guide. Recheck the links before
submission. Keep the notice and sources in the listing itself.

For this correction, update the full description on the default pt-BR listing
and resubmit the existing production release, 1.0.0 (4), for Brazil. A submitted
change still needs approval before the app becomes available.

## Doing it through a browser extension

Lessons from the other apps of the same account, December 2026:

- The extension accepts files of up to about 10 MB. The bundle has 9.5 MB since the
  symbols of SQLite stay out of it; above the limit, the owner picks the file.
- Read a checkbox back after setting it: a click may land on the row above.
- Wait for each image to appear before adding the next one; the order of the
  screenshots is the order of arrival.
