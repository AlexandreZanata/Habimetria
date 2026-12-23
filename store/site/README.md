# Public Pages — habimetria.comerc.app.br

Three static pages, without scripts, cookies or files from other sites. Google
asks for the home page before it checks the brand of the
[Google Drive connection](../google_drive_setup.md); Play asks for the policy.
Nothing here is published automatically.

| Address | Content |
|---|---|
| `https://habimetria.comerc.app.br/` | [home.html](home.html): what the app does and why it asks for Google data |
| `https://habimetria.comerc.app.br/privacidade/` | [privacy_policy.md](../pt-BR/privacy_policy.md) |
| `https://habimetria.comerc.app.br/termos/` | [terms.md](../pt-BR/terms.md) |

## Files

- [build.py](build.py): fills the owner's fields and writes the folder.
- [render.py](render.py): Markdown of the two texts to HTML; stops on anything
  it does not know.
- [layout.html](layout.html), [not_found.html](not_found.html),
  [style.css](style.css): what every page shares. Colors follow the
  [design system](../../docs/05-mobile/design-system.md); icon and fonts are
  copied from the app when building.
- `images/concluida.webp`: capture of the release build with a fictitious
  address. Take it again when that screen changes.
- [_headers](_headers): security headers, and keeps the `pages.dev` copy out of
  search results.
- [site_test.py](site_test.py): runs with `make verify-store`.
- `owner.json`: data of the publisher, ignored by Git because this repository
  is public. [owner.example.json](owner.example.json) is the model.

## Look at a draft

`make site` writes `store/site/build/rascunho`, marked as a draft on every
page. To open it: `python3 -m http.server 8911 --directory store/site/build/rascunho`.

## Publish

1. Settle the two open decisions and have the policy and the terms reviewed by
   a lawyer: [before publishing](../README.md#before-publishing).
2. Copy `owner.example.json` to `owner.json` and fill it. `play_url` stays empty
   until the app is on Google Play; then it shows the download button.
3. `make site-publish` writes `store/site/build/publicar`. While a field is
   missing it stops and leaves no folder to upload.
4. In Cloudflare, the account that holds `comerc.app.br`: `Workers & Pages` >
   `Create application` > `Get started` > `Drag and drop your files`. Name the
   project, drop the folder `publicar` and choose `Deploy site`.
5. In the project: `Custom domains` > `Set up a custom domain` >
   `habimetria.comerc.app.br`. Cloudflare creates the DNS record. Creating the
   record by hand first gives error 522.
6. Open the three addresses without being signed in anywhere, on a phone too.
7. Build the app with
   `-Pvault.privacyPolicyUrl=https://habimetria.comerc.app.br/privacidade/`.

A later change means building again and uploading the whole folder.

Read on 2026-12-23: [upload](https://developers.cloudflare.com/pages/get-started/direct-upload/)
and [domains](https://developers.cloudflare.com/pages/configuration/custom-domains/).
For new sites Cloudflare now recommends Workers, but documents it only through
the command line or its API; the same folder works there. The upload itself was
not tried.

The site of the company in `comerc.app.br` is another project. Only the name
`habimetria` below it is used here.
