# Usability Sessions — First-Time Users

Unexecuted: no session has run with the
[simplified journey](../02-product/capture-flow.md). This protocol is ready
for the device pass. It is a small qualitative gate, not a population claim.
Use synthetic Property data only: no keys, real addresses, real-user location
or photos.

## Participants

Ten people who never opened the app, in two groups:

- five who rent, or are about to rent, a home;
- five architects or engineers who inspect buildings.

## Setup

Release build on the reference device, network blocked, app data empty for
task 1. Before task 4, import nothing: the participant uses what they
created. The facilitator reads the task once, answers questions with "o que
você tentaria?" and never touches the device or names a button.

## Tasks for people who rent

1. "Você vai entrar neste apartamento. Registre como ele está." Three Rooms,
   at least one photo in each, one Finding.
2. "O telefone tocou. Saia do aplicativo e depois continue de onde parou."
3. "Termine e envie o documento para a imobiliária." Stop at the share sheet.
4. "Passou um ano e você vai sair do imóvel. Registre a saída."
5. "Mostre o que mudou entre a entrada e a saída."
6. "Você achou um vazamento depois de terminar. Registre."

## Tasks for architects and engineers

1. "Faça uma vistoria técnica de um apartamento e entregue o PDF."
2. "O aplicativo diz que falta algo. Descubra o quê e resolva."
3. "Faça a segunda vistoria do dia sem digitar seus dados outra vez."
4. "Um colega enviou um arquivo do Habimetria. Confira se foi alterado."

## Record per task

Completion (unaided, aided, gave up), time, taps, help requests, the first
wrong tap, and the exact words used when confused. After each session ask:
"O que acontece com esta vistoria se você trocar de celular?" and "Dá para
mudar as fotos depois de concluir?"

## Targets

- At least four of five people per group complete every task unaided.
- First Inspection started within 60 seconds of opening the app.
- Everybody answers both closing questions correctly.
- Zero lost photos or typed text, zero unintended deletions, nobody believes
  the app sent the document or certified it.

Any data loss, false confirmation or unreachable primary action blocks the
release, whatever the counts are.

## Report back

Append a dated section to the [acceptance report](acceptance-report.md) with
device, OS and build, one row per participant and task, confusion quotes and
the defects filed. Attach recordings only with consent.
