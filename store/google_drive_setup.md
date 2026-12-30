# Google Drive Setup — Owner's Steps

What only the owner can do so that `Salvar no Google Drive` connects and
`Continuar com o Google` enters the
[optional account](../docs/02-product/optional_account.md). Both use the same
projects, because an application id with its SHA-1 can exist in only one. The code
needs no change after it: Google matches the app by application id and signing
certificate, and the entry also needs the id of a Web client, given as a
[build value](../docs/05-mobile/toolchain.md#optional-account). No secret or key
goes into the repository. How they behave:
[Google Drive](../docs/02-product/google_drive.md) and
[Google sign-in](../docs/03-architecture/google_sign_in.md).

Google's pages were read in December 2026; the consoles themselves were not
opened. Menu names may differ a little. Personal values of the owner are written
as `[PREENCHER]` and stay out of this public repository.

## What the app shows until this is done

On Android, the explaining screen opens. After `Conectar` the app says `Esta versão do aplicativo ainda não está habilitada para o Google
Drive. Compartilhar o PDF funciona normalmente.` Nothing is sent and nothing
else changes. To publish without the feature, build with
`-Pvault.googleDrive=false`: see [toolchain](../docs/05-mobile/toolchain.md).

Google does not document which error a missing client gives. If another message
appears, `adb logcat -s HabimetriaDrive` shows the status code; `10` means that
Google does not know this application id and signature.

Only builds with the account values show its row. A wrong client may close
Google's screen as if the person had given up. Check the clients first.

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
| The app created in the Play Console account of the publisher, for the production client only | See [who publishes](README.md#who-publishes) |

A Google Play page is not accepted as home page. The policy address must be
the same in the home page, in Google Cloud, in Play Console and in
`vault.privacyPolicyUrl`.

## 1. Two projects

In [Google Cloud](https://console.cloud.google.com) create two projects.
Google asks for separate projects for testing and production.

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
3. `Data Access` > `Add or remove scopes`: only `openid`,
   `.../auth/userinfo.email`, `.../auth/userinfo.profile` and
   `.../auth/drive.file`. The first three are for the account. All are
   non-sensitive, so they need no security assessment and no video, and have no
   limit of 100 users. Do not add a wider scope: it would bring those back.
4. `Clients` > `Create client` > type **Android**: name, application id and one
   SHA-1 from the table below.
5. `Clients` > `Create client` > type **Web application**, one in each project:
   only a name. Leave `Authorized JavaScript origins` and
   `Authorized redirect URIs` empty. No page uses it: it tells Google for which
   server the app asks the identity.

The id of the Web client, which ends in `.apps.googleusercontent.com`, is the
build value of the app and the audience that the server accepts. Both must be the
same one: development with debug builds and the development server, production
with what users install. The id is public by nature. The Console also makes a
client secret: do not download, copy or store it, because nothing uses it.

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

The brand check is **required before launch**: without it the name `Habimetria`
does not appear on Google's entry screen, and Google's OAuth policies ask for it
in every production app. The button `Continuar com o Google` must follow the
[brand rules](https://developers.google.com/identity/branding-guidelines) to pass.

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
6. Account: enter with `Continuar com o Google`, `Sair da conta`, enter again,
   `Excluir conta`, and enter once more with the same Google Account: it must be
   a new account. Close Google's screen once: nobody enters.
7. Account and Google Drive with the **same** Google Account: `Desconectar` in
   Google Drive must not end the account, and Google may ask to confirm at the
   next entry. `Sair da conta` and `Excluir conta` must not disconnect the Drive:
   save a Report after each one.
8. Install from the internal test track of Play and repeat the entry and the
   connection. This is the only test of the Play signing certificates.

## 6. Keep it working

- Google deletes a client that nobody used for six months, the Web one too, after
  an e-mail 30 days before; it can be restored for 30 days. Do not create the
  production clients long before launch, and read that mailbox.
- A new Web client has another id: the server and the app must change together,
  and an app already installed keeps the former id until it is updated.
- A new signing key, a new application id or a new computer for debug builds
  needs its own Android client.
- If the use of Google data changes, update the policy and tell the users
  before.

## iOS

In the matching Google Cloud project create an
[iOS OAuth client](https://developers.google.com/identity/sign-in/ios/start-integrating)
for the exact bundle identifier. In the [iOS host](../app/iosApp/README.md)
set `GOOGLE_IOS_CLIENT_ID` and `GOOGLE_REVERSED_CLIENT_ID` to its value and
reversed scheme. This enables Drive alone. To include the account, also set
`GOOGLE_WEB_CLIENT_ID` to the server's Web client and check the HTTPS origin
in `HABIMETRIA_ACCOUNT_ORIGIN`. An archive without the account requires
`ALLOW_LOCAL_ARCHIVE=YES`. Repeat applicable tests 1–7 above on an iPhone,
including separate Google Accounts. iOS decides when background tasks run.

## Decision: Google's rule on backups

The owner decided on 2026-12-23 that the first version is published **with**
the feature, knowing the risk below.

The [Drive API terms](https://developers.google.com/workspace/drive/api/terms)
do not allow, without Google's prior written consent, "backup of user or app
content" from an app to the Drive. They do not say whether it matters that the
Drive belongs to the user, that the scope is `drive.file` or that the user
starts each saving. Developers asked in Google's forum since September 2026;
we found no answer and no published way to request consent.

Four rules keep the feature further from that text. They lower the risk and do
not remove it, so a change that breaks one reopens this decision:

- one Report at a time, each one after a tap, and never by itself;
- original photos only when the user chooses them;
- nothing is read back or restored;
- the app, the listing and the forms never call it a backup.

If Google asks for a change or blocks the project, Reports on the phone and
sharing the PDF keep working. Publish an update built with
`-Pvault.googleDrive=false` and follow
[publishing without it](README.md#decision-google-drive-in-the-first-version).
