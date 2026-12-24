# Interface Vocabulary (pt-BR)

One word per idea, the same in the app and in the PDF. Domain names, stored
codes and file formats do not change; this is presentation only.

| Domain | In the interface | Never |
|---|---|---|
| Inspection | `vistoria` | inspeção, laudo |
| `kind = entry` | `Entrada` / `Vistoria de entrada` | |
| `kind = exit` | `Saída` / `Vistoria de saída` | |
| `kind = technical` | `Vistoria técnica` | Profissional |
| Property | `imóvel` | propriedade |
| Room | `cômodo` (PDF: `ambiente`) | sala as a generic |
| Evidence | `foto` | evidência |
| Finding | `problema` (PDF: `observação`) | achado |
| Occurrence | `problema depois da vistoria` | ocorrência |
| Coverage | `faltam`, `pronto` | cobertura, percent |
| Not applicable | `não tem neste cômodo` | N/A |
| Openings | `Portas e janelas` | Aberturas |
| Sealing | `finalizar` | lacrar as a button |
| SEALED | `Concluída` + lock icon | Selada, Lacrada |
| Report | `relatório`, `PDF` | |
| Package | `arquivos para conferência (ZIP)` | pacote, manifesto |
| Copy in the [Google Drive](google_drive.md) | `Salvo no Google Drive`, always in full | `Drive`, backup, cópia de segurança |
| [Optional account](optional_account.md) | `Conta do Habimetria`, `Sair da conta`, `Excluir conta`, `Encerrar acesso` | login, backup, sincronizar, nuvem |
| Google Account | `Conta do Google` | |

`Lacre` appears in the finish confirmation, in `Ajuda` and in the PDF, where
`LACRADA NO DISPOSITIVO` states that the seal is local. Digests, receipts,
key identifiers and format versions appear only under `Detalhes técnicos`.

## Rules

- Short sentences, concrete verbs, no exclamation of success for routine
  steps. Buttons say what happens: `Compartilhar PDF`, not `Continuar`.
- An error says what happened, what is safe and what to do next. It never
  says only "try again" when trying again cannot help.
- Dates read `22/12/2026 às 14:30`. Stored values stay ISO.
- Counts agree in number: `1 foto`, `2 fotos`.
- Never claim proof, certification, approval, legal validity or agreement by
  another party. Device time and place are described as informed by the
  device.
- Say "neste celular" for local durability. Server words are reserved for
  server states.
