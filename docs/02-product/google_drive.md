# Google Drive — Save a Report in the User's Own Account

Optional and free: the storage belongs to the user, nothing passes through
Habimetria (see [service monetization](service_monetization.md)). The app stays
complete without it. How it is built:
[Drive export](../03-architecture/drive_export.md).

It saves files the user chose, one Report at a time. It is not a backup: the
app never restores anything from the Drive, never sends anything by itself and
never calls it `backup` or `cópia de segurança`. Google allows apps to back up
content to the Drive only with its written consent.

## What is saved

One folder tree that the app creates and that a person can browse:

```text
Habimetria/
  Rua das Flores, 42, Apto 101 - Centro/
    Vistoria de entrada - 2026-12-23/
      Vistoria de entrada - Rua das Flores... - 2026-12-23.pdf
      Fotos/
        01 Sala/
          01 Visão geral.jpg
          02 Detalhe do problema.jpg
```

- Each time, the user chooses `Só o PDF` or `PDF e fotos originais`. The last
  choice comes selected. The second one says that original photos may carry the
  place where they were taken.
- Only concluded Inspections, with the exact bytes stored on the phone. A new
  version of a PDF is another file; nothing is overwritten.
- Never saved: DRAFT work, `Meus dados`, attached ART/RRT files, certificates,
  signed copies and the ZIP. The user can still share those by hand.

## Connecting

One screen comes before Google's own: what will be saved and where, that the
app only reaches files it created there, that Habimetria does not receive them, a
link to the privacy policy when it is published, and `Conectar`. It opens from
the concluded page or from `Ajustes` > `Google Drive`, never at launch.
Refusing changes nothing else in the app.

## Concluded page

One panel says where the copy is:

| State | Text | Action |
|---|---|---|
| Not connected or never saved | `Guarde este relatório também no seu Google Drive.` | `Salvar no Google Drive` |
| Waiting | `Na fila. Será enviado quando houver conexão com o Google.` (or `Wi-Fi`) | `Cancelar envio` |
| Sending | `Enviando 3 de 24` | `Cancelar envio` |
| Saved | `Salvo no Google Drive em 23/12/2026 às 14:30` | `Abrir no Google Drive` |
| Not saved | the reason and what to do | the one that can help, and `Cancelar envio` |

`Salvar no Google Drive` without a connection goes through the connecting
screen and then asks what to save. A Report saved only as PDF still offers the
photos later.

What can help is `Tentar de novo`, `Conectar de novo` or, when a file on the
phone is damaged and trying again cannot work, `Salvar só o PDF` (a photo was
in the list) or `Conferir este relatório` (only the PDF). `Cancelar envio`
gives up what was not sent, so a problem nobody will solve does not stay on
the page; what Google already confirmed is then shown as saved.

After reconnecting with a different Google Account, each pending Report
requires its own `Confirmar envio` tap. Its panel names the files and the new
account email when available. The user can also cancel. Confirming another
Report on that account does not ask for permission again.

The state belongs to one PDF version. A new version starts as never saved, and
the panel says so when other files of the Inspection are already there.

## `Ajustes` > `Google Drive`

The account e-mail when Google informs it, `Abrir pasta`, `Enviar só por
Wi-Fi` (off) and `Desconectar`. Disconnecting stops what was not sent and gives
the permission back. Files already in the Drive stay there, but the app forgets
them, and connecting again starts a new folder, because Google no longer shows
the old one to the app. When Google could not be told, the page says how to
remove the access in the Google account.

When Google stops accepting the permission, the row says
`Conecte de novo para enviar` and the page offers `Conectar de novo`. The app
learns it from a sending that failed: showing the page asks nothing of Google.

## Rules

- `Salvo no Google Drive` appears only after Google confirms every file with
  the same digest as the one on the phone. Before that it is waiting or
  sending, never saved.
- Finishing an Inspection never waits for the Drive and never fails because of
  it. Without a signal the copy waits and leaves by itself later, also with
  the app closed.
- Failures that pass (no signal, busy service) are retried without asking.
  Failures the user must solve stop and say so: full Drive, permission
  removed, blocked by the company's administrator, file missing or altered on
  the phone.
- A folder the user moved or renamed keeps receiving files. One that was
  deleted is created again for the next Report.
- Deleting an Inspection, a Report or everything on the phone cancels what was
  not sent and does not touch the Drive. The confirmation says so when a copy
  exists.
- The app never shares a Drive folder with anyone.
- Android phones without Google services and iOS builds without a registered
  Google client hide the feature. Sharing the PDF to the Drive app stays
  available. iOS decides when background sending may run. Opening the app
  also resumes waiting deliveries.
- The name is always written in full: `Google Drive`. The account it uses is the
  `Conta do Google`, never `sua conta` alone: the
  [optional account](optional_account.md) is another thing.
