# Google Drive Setup — Owner's Steps

What only the owner can do so that `Salvar no Google Drive` connects. The code
needs no change after it: Google matches the app by application id and signing
certificate, so no client ID, secret or key goes into the repository. How the
feature behaves: [Google Drive](../docs/02-product/google_drive.md).

Google's pages were read in December 2026; the consoles themselves were not
opened. Menu names may differ a little. Personal values of the owner are written
as `[PREENCHER]` and stay out of this public repository.

## What the app shows until this is done

The feature is visible. The explaining screen opens, and after `Conectar` the
app says `Esta versão do aplicativo ainda não está habilitada para o Google
Drive. Compartilhar o PDF funciona normalmente.` Nothing is sent and nothing
else changes. To publish without the feature, build with
`-Pvault.googleDrive=false`: see [toolchain](../docs/05-mobile/toolchain.md).

Google does not document which error a missing client gives. If another message
appears, `adb logcat -s HabimetriaDrive` shows the status code; `10` means that
Google does not know this application id and signature.

## Before starting

| Needed | Value |
|---|---|
| Final application id (`vault.applicationId`), permanent after the first upload | `br.app.comerc.habimetria` |
| Domain controlled by the owner | `comerc.app.br` |
| Public home page of the app, without login, on that domain | `https://habimetria.comerc.app.br/`, once [published](site/README.md) |
| Privacy policy on the same domain, linked from the home page | `https://habimetria.comerc.app.br/privacidade/` |
| Terms of use on the same domain | `https://habimetria.comerc.app.br/termos/` |
| Support e-mail | [PREENCHER] |
| Google account that will own the projects, with two-step verification | [PREENCHER] |
| Play Console account with the app created in it, for the production client only | See [who publishes](README.md#open-decision-who-publishes) |

A Google Play page is not accepted as home page. The policy address must be
the same in the home page, in Google Cloud, in Play Console and in
`vault.privacyPolicyUrl`.

## 1. Two projects

In [Google Cloud](https://console.cloud.google.com) create two projects.
Google asks for separate ones for testing and production, and production must
not hold test versions of the app.

| Project | Used by | Status |
|---|---|---|
| `[PREENCHER]`, development | debug builds | stays in `Testing` |
| `[PREENCHER]`, production | what users install | `In production` |

The Drive API is free at this use and needs no billing account.

## 2. In each project

1. `APIs & Services` > `Library` > `Google Drive API` > `Enable`.
2. `Google Auth platform` > `Branding` > `Get started`: app name `Habimetria`,
   support e-mail, contact e-mail. Audience: **External**. Never choose
   `Personal`: it works for one account only and cannot be changed.
3. `Data Access` > `Add or remove scopes`: only `.../auth/drive.file`. It is
   non-sensitive, so it needs no security assessment and no video, and has no
   limit of 100 users. Do not add a wider scope: it would bring those back.
4. `Clients` > `Create client` > type **Android**: name, application id and one
   SHA-1 from the table below. No `Web application` client is needed, because
   there is no server.

| Project | Certificate | Where its SHA-1 is |
|---|---|---|
| Development | debug key of each computer that builds | `keytool -list -v -keystore ~/.android/debug.keystore -storepass android` |
| Production | every Play app signing key | Play Console, page `Play app signing`, section `App signing key` |
| Production | upload key, only for release builds installed outside Play | `keytool -list -v -keystore <file>.p12 -alias upload` |

- The development project can be done now. The production client waits for the
  app in Play Console. If its page shows no key yet, upload the signed bundle to
  the internal test first; that upload makes the application id permanent.
- Google signs what users install, so the upload key alone is not enough. New
  apps may have three app signing keys: register each one, one client per
  SHA-1.
- An application id with its SHA-1 can exist in one project only, counting
  Firebase projects too.
- A new client may take from five minutes to a few hours to work.

## 3. Audience

- Development: `Audience` > `Test users`: add the accounts that will test, up
  to 100. A permission given in `Testing` ends after seven days, so the app
  asks to connect again every week. That is expected.
- Production: `Audience` > `Publish app`, until it shows `In production`.

## 4. Domain and brand, production only

Without the brand check users see the domain instead of the name and logo on
Google's screen. Google's help calls it optional for this scope; its OAuth
policies ask for it in every production app. Do it before launch.

1. In [Search Console](https://search.google.com/search-console) add
   `comerc.app.br` as a `Domain` property, which also covers the name below it,
   and create in Cloudflare the DNS record it shows, usually `TXT`. The record
   must stay there. Use an account that is Owner or Editor of the
   production project.
2. In `Branding` fill home page, privacy policy, terms, authorized domain and
   the logo: square, 120 x 120 px, up to 1 MB, JPG, PNG or BMP.
3. `Verify branding`. The automatic check takes minutes; a manual one usually
   takes two or three business days.
4. When it says `Ready to publish`, use `Publish branding` within seven days.

Changing the logo later needs a new check.

## 5. Test

On a phone with Google services and a test account, never with real client
data in the development project:

1. Install a build signed with a registered certificate. Connect, save a PDF,
   then the photos, and open the folder.
2. Turn the network off, save, close the app and turn the network on: the file
   must leave by itself, usually within minutes. An idle phone may wait longer.
3. Rotate the phone and leave the app while Google's screen is open.
4. Refuse the permission. Remove the access in the
   [Google account](https://myaccount.google.com/linkedapps) and save again:
   the app must ask to connect again.
5. `Desconectar`, connect again and save: a new folder is expected.
6. Install from the internal test track of Play. This is the only test of the
   Play signing certificates.

## 6. Keep it working

- Google deletes a client that nobody used for six months, after an e-mail 30
  days before; it can be restored for 30 days. Do not create the production
  clients long before launch, and read that mailbox.
- A new signing key, a new application id or a new computer for debug builds
  needs its own Android client.
- If the use of Google data changes, update the policy and tell the users
  before.

## Open decision: Google's rule on backups

The [Drive API terms](https://developers.google.com/workspace/drive/api/terms)
do not allow, without Google's prior written consent, "backup of user or app
content" from an app to the Drive. They do not say whether it matters that the
Drive belongs to the user, that the scope is `drive.file` or that the user
starts each saving. Developers asked in Google's forum since September 2026;
we found no answer and no published way to request consent.

What we chose because it is further from that text, which lowers the risk and
does not remove it:

- one Report at a time, each one after a tap, and never by itself;
- original photos only when the user chooses them;
- nothing is read back or restored;
- the app, the listing and the forms never call it a backup.

The options, all supported by the code as it is:

| Option | Consequence |
|---|---|
| Publish with the feature | Google may still ask for a change or block the project. Reports on the phone and sharing do not depend on it |
| Ask Google first | Publish with `-Pvault.googleDrive=false` meanwhile and turn it on in a later version |
| Leave it out | Sharing the PDF to the Google Drive app keeps working and does not use the Drive API |

Decision of the owner: [PREENCHER], date: [PREENCHER].
