# Public Pages — habimetria.comerc.app.br

Four static pages, without scripts, cookies or files from other sites. Google
asks for the home page before it checks the brand of the
[entry and the Google Drive connection](../google_drive_setup.md); Play asks for
the policy and for the page that deletes the account. The first three are on the
air since 2026-12-23. Nothing here is published automatically.

| Address | Content |
|---|---|
| `https://habimetria.comerc.app.br/` | [home.html](home.html): what the app does and why it asks for Google data |
| `https://habimetria.comerc.app.br/privacidade/` | [privacy_policy.md](../pt-BR/privacy_policy.md), [privacy_google.md](../pt-BR/privacy_google.md) and [privacy_rights.md](../pt-BR/privacy_rights.md), as one text |
| `https://habimetria.comerc.app.br/termos/` | [terms.md](../pt-BR/terms.md) |
| `https://habimetria.comerc.app.br/excluir-conta/` | [account_deletion.md](../pt-BR/account_deletion.md): how to delete the account, in the app or by e-mail. The app and Play Console open it, so the address never changes |

The deletion page asks by e-mail because the security headers block forms. Whoever
reads the privacy mailbox answers in up to 15 days, following
[account deletion](../../docs/03-architecture/account_deletion.md#other-ways-to-ask).

## Files

- [build.py](build.py): fills the owner's fields and writes the folder.
- [render.py](render.py): Markdown of those texts to HTML, with simple tables;
  stops on anything it does not know.
- [layout.html](layout.html), [not_found.html](not_found.html),
  [style.css](style.css): what every page shares. Colors follow the
  [design system](../../docs/05-mobile/design-system.md); icon and fonts are
  copied from the app when building.
- `images/concluida.webp`: the listing capture
  [phone_6.png](../pt-BR/images/README.md), 648 px wide. Make it again when that
  screen changes.
- [server.sh](server.sh) and [habimetria.caddy](habimetria.caddy): put the pages
  on the owner's server, with the security headers, and take them away.
- [site_test.py](site_test.py): runs with `make verify-store`.
- `owner.json`: data of the publisher, ignored by Git because this repository
  is public. [owner.example.json](owner.example.json) is the model.

## Look at a draft

`make site` writes `store/site/build/rascunho`, marked as a draft on every
page. To open it: `python3 -m http.server 8911 --directory store/site/build/rascunho`.

## Publish

1. Have the policy and the terms reviewed by a lawyer:
   [before publishing](../README.md#before-publishing).
2. Copy `owner.example.json` to `owner.json` and fill it with the data of the
   [publisher](../README.md#who-publishes). `privacy_email` appears only in the
   policy and in the deletion page; `effective_date` is the day of the upload.
   `legal_bases` is the text of the lawyer for the account, from the
   [proposal](../../docs/06-roadmap/commercial/store_compliance.md#legal-questions-of-the-account).
   `play_url` stays empty until the app is on Google Play; then it shows the
   download button.
3. `make site-publish` writes `store/site/build/publicar`. While a field is
   missing it stops and leaves no folder to upload.
4. Commit, then `store/site/server.sh publish HOST`. `HOST` is the SSH name of
   the server that already holds `comerc.app.br`; it is not written here because
   this repository is public. The script builds the pages again and keeps every
   earlier release.
5. In Cloudflare, `comerc.app.br` > `DNS`: an `A` record `habimetria` with the
   address of that server, proxied like the record of `comerc.app.br`.
6. `store/site/server.sh enable HOST` adds the site to Caddy, which asks for the
   certificate by itself. It refuses to start before the DNS record exists, and
   an invalid configuration is undone without being loaded.
7. Open the four addresses without being signed in anywhere, on a phone too,
   and check that `https://comerc.app.br/` still answers.
8. Build the app with
   `-Pvault.privacyPolicyUrl=https://habimetria.comerc.app.br/privacidade/`.

A later change is step 4 again. Cloudflare may show the former image, style or font
for up to four hours. `server.sh back HOST` shows the release before
the current one and `server.sh disable HOST` takes the address off the air.

That server holds other live sites, so the script touches only the files of
Habimetria and one line of the Caddyfile. In the first minute after `enable` the
address answers `525`, until the certificate arrives. On 2026-12-23 the pages went
on the air this way, before the legal review, by the owner's decision, and the
other sites of the server answered as before. `back` and `disable` ran only
against an isolated Caddy on a development computer.

The site of the company in `comerc.app.br` is another project. Only the name
`habimetria` below it is used here.
