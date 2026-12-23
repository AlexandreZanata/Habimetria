# Reviewer Access — Google Play

Text for Play Console > App content > `Sign-in details` (it was called
`App access`). Google asks for it in English, and for what is needed to reach
every function, also the ones that use a Google account.

Add one set of instructions and paste:

```text
Habimetria has no account and no login. Every function works right after
installation, without credentials, except one optional function.

Optional function: saving a finished report in the user's own Google Drive.
1. Tap "Nova vistoria", choose "Entrada no imóvel", type any street, number
   and district ("Bairro") and tap "Continuar". Tap "Sala", then
   "Começar fotos (1 cômodo)".
2. Tap "Fotografar Sala", then "Foto: visão geral", and take one photo (the
   location question is optional: "Agora não"). Tap the back arrow to return
   to the room list, tap "Revisar assim mesmo", then "Finalizar vistoria" and
   "Finalizar e gerar PDF".
3. On the finished inspection tap "Salvar no Google Drive", read the screen
   and tap "Conectar".
4. Choose any Google account and accept Google's permission screen. The scope
   is drive.file: the app only sees files it created.
5. Choose "Só o PDF" and tap "Salvar no Google Drive". The folder
   "Habimetria" appears in that Google Drive.
To disconnect: Ajustes > Google Drive > Desconectar.

Any Google account works. The app has no server: files go from the phone to
that account and the developer receives nothing. Refusing the permission
changes nothing else in the app.
```

## Before pasting

- Follow the steps on the build that will be uploaded, and correct the ones
  that changed. They were written from the documents, not from a device.
- `Any Google account works` is true only when the Google Cloud project is
  `In production`. See [Google Drive setup](google_drive_setup.md).
- If Google asks for credentials, create an account only for the review, with
  no personal data and no second step that expires. Type them in Play Console;
  never write them in this repository, which is public.
- A build without the function needs none of this: answer that everything is
  available without special access.
