# Optional Account

A person may enter Habimetria with their Google Account. Nobody has to: every
local feature works the same without it, as the
[monetization contract](service_monetization.md) requires. How it is checked
and stored: [Google sign-in](../03-architecture/google_sign_in.md) and
[account deletion](../03-architecture/account_deletion.md).

Owner's decision on 2026-12-23: the first public version offers the account,
only with Google, and only to identify the person.

## What it is for

It tells Habimetria who the person is, shows the phones where they entered and
lets them end each one, and gives support a way to know who is asking. It does
not send, copy or recover any Inspection, photo or Report. The screen says so
before the person enters: `Hoje a conta só identifica você. Ela não guarda as
suas vistorias.` A later use of this data needs a new text and a new question.

It is not the [Google Drive](google_drive.md) connection. Each one is asked for
by itself and may use another Google Account. Leaving one does not end the other
in the app. Google, however, keeps one permission per app and Google Account: after
`Desconectar` in Google Drive, Google may ask to confirm again at the next entry.

## Where it appears

`Ajustes` > `Conta do Habimetria`, and only there. No question at the first
opening, no reminder, no locked feature. The row exists only in builds
[with the account](../05-mobile/toolchain.md#optional-account). iOS uses
[its own client](../../store/google_drive_setup.md#ios) and opens Google's page in
the system authentication sheet. On an Android phone without Google services
the row appears only while a session is saved, so that
leaving and deleting stay possible.

## States

| State | What the screen shows |
|---|---|
| Out | What the account is for and what is stored, that it is for adults, `Continuar com o Google`, links to the terms, to the policy and to `Excluir uma conta` |
| In | Name and e-mail, the phones, `Sair da conta`, `Excluir conta`. The phone in the hand is `Este celular` |
| In, without network | `Sem internet agora. Você continua na sua conta.` and `Tentar de novo` |
| In, service down | That the service did not answer as it should, that the inspections are not affected, and `Tentar de novo` |
| Session ended | `Seu acesso terminou`, that this does not delete the account, that entering again opens a new one if it was deleted, and all of Out |
| Deletion without an answer | `Não deu para confirmar a exclusão.` and `Verificar`. It never asks to enter again |

A session lasts at most 30 days. Without network the saved session is kept. An
access refused in the middle is first renewed: only a refused renewal ends the session.

`Verificar` renews the session, and only that answer says how the deletion
[ended](../03-architecture/account_deletion.md#in-the-app). Opening the page does the
same, also after the app was closed. The person reads one of these, also when they left
the page before the answer came:

| The renewal says | What the person reads |
|---|---|
| The account was deleted | `Sua Conta do Habimetria foi excluída`, on the page Out |
| The account exists | That it was not deleted, on the page In |
| The account exists, the session ended | That it was not deleted and to enter again to delete it, on the page Session ended |
| Nothing: the time of the session passed, or it gives an unknown reason | That nobody can tell any more, and both ways to be sure, on the page Session ended |

The app never says that the account still exists when it does not know: it may have been
deleted on another phone, by e-mail or after 24 months without use.

| What happened at the entry | What the person reads |
|---|---|
| Google's screen closed | A neutral line: they did not enter, and how to try again |
| Google offered no account | How to add one in Android, and to update Google Play Services: before Android 14 most of Google's failures give this answer |
| Google did not answer | To check the internet and tap again |
| Google services old or off | To update Google Play Services |
| Google accepted, the server refused | To try another Google Account |
| E-mail already in another account | That, and the address of the deletion page |
| Too many tries, or service down | To wait, and that the inspections are not affected |

## Leaving and deleting

- `Sair da conta` ends the session of this phone. The account stays.
- `Encerrar acesso` ends the session of another phone.
- `Excluir conta` asks once and erases the account at the server at once. The
  question says what is erased, what stays and for how long, and that the
  Inspections of the phone and the files in Google Drive are not touched. The copies
  of the server may still have the name and the e-mail for the time it says.
- Who left, lost the phone or removed the app uses the public page
  `https://habimetria.comerc.app.br/excluir-conta/`. The states without a session
  link to it.
- `Apagar todos os dados deste celular` also leaves the account on this phone, even
  without network. When a session is saved, it says first that this does not delete the
  account and where to do it; while a deletion has no answer, to use `Verificar` before.
  If Google or the server could not be told, the start screen says it until it is closed.

## Words

`Conta do Habimetria`, always in full where Google Drive is near; `Sair da conta`,
`Excluir conta`, `Encerrar acesso`, `Este celular`. Never `backup`,
`sincronizar` or `nuvem`: the account does none of these.

The entry button follows Google's
[brand rules](https://developers.google.com/identity/branding-guidelines): text
`Continuar com o Google`, the colored `G`, and Google's own light and dark colors.
It is the one button of the app that does not use the app's style. The rules name
Google Sans Medium as its font, which the app does not carry: the button uses the
sans font of the phone, a difference that the owner has not decided yet.
