# Reviewer Access — Google Play

Text for Play Console > App content > `Sign-in details` (it was called
`App access`). Google asks for it in English, and for what is needed to reach
every function, also the ones that use a Google account.

Choose that parts of the app are restricted and add one set of instructions,
named `Optional functions with a Google Account`, with the Google account of the
review in the fields of user name and password. The field `other information`
takes 500 characters; paste:

```text
Every inspection function works without login. Two optional functions use a Google Account. 1) Habimetria account: Ajustes > Conta do Habimetria > Continuar com o Google. Delete it there with Excluir conta. 2) Save to Google Drive: Nova vistoria > Entrada no imóvel > any address > Sala > one photo > Finalizar vistoria, then Salvar no Google Drive > Conectar. Both work in any country, any number of times. No payment, code or invitation is needed.
```

The page only saves with the box ticked that says that these details give full
access. Tick it only when the account above is typed and works: without it the
statement is false. `Target audience` opens after this page is saved.

## Full steps

For an answer to the review team, or for whoever tests before sending:

```text
Every inspection function works right after installation, without credentials.
Two optional functions use a Google account. Use the account given here.

Optional function 1: Habimetria account (Sign in with Google).
1. Tap "Ajustes", then "Conta do Habimetria", then "Continuar com o Google",
   and choose the Google account.
2. The screen shows the name, the e-mail and the phones signed in. This phone
   is "Este celular".
3. "Sair da conta" signs out. The account stays, and you can sign in again.
4. "Excluir conta" asks once and deletes the account at once. The same Google
   account can sign in again later and becomes a new account.
Without the app, deletion is requested at
https://habimetria.comerc.app.br/excluir-conta/
The account only identifies the user. It stores no inspection and unlocks
nothing: the rest of the app works the same without it.

Optional function 2: saving a finished report in the user's own Google Drive.
It does not need function 1.
1. Tap "Nova vistoria", choose "Entrada no imóvel", type any street, number
   and district ("Bairro") and tap "Continuar". Tap "Sala", then
   "Começar fotos (1 cômodo)".
2. Tap "Fotografar Sala", then "Foto: visão geral", and take one photo (the
   location question is optional: "Agora não"). Tap the back arrow to return
   to the room list, tap "Revisar assim mesmo", then "Finalizar vistoria" and
   "Finalizar e gerar PDF".
3. On the finished inspection tap "Salvar no Google Drive", read the screen
   and tap "Conectar".
4. Choose the Google account and accept Google's permission screen. The scope
   is drive.file: the app only sees files it created.
5. Choose "Só o PDF" and tap "Salvar no Google Drive". The folder
   "Habimetria" appears in that Google Drive.
To disconnect: Ajustes > Google Drive > Desconectar.

Inspections, photos and reports never reach the developer: they go from the
phone to that Google Drive. If the user signs in, the developer's server
receives the name, the e-mail, the Google account identifier, the model of the
phone, a random identifier of the installation, the dates of use and the IP
address. Refusing any of this changes nothing else in the app.
```

## Before pasting

- Follow the steps on the build that will be uploaded, and correct the ones
  that changed. They were written from the documents, not from a device.
- **owner** Create one Google account only for the review, with no personal data
  and no second step. It must always work, more than once and from any country.
  Type it only in Play Console; never write it in this repository, which is
  public.
- Any Google account can enter only when the Google Cloud project is
  `In production`. See [Google Drive setup](google_drive_setup.md).
- The server and the pages must answer abroad too: do not block countries in
  Cloudflare, because the reviewers may be outside Brazil.
- A build without one of the functions needs its part taken out. Without both,
  answer that everything is available without special access.
