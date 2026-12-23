# Respostas para o Google Play Console

Proposta para a versão local com a função opcional `Salvar no Google Drive`.
**Quem responde ao formulário é o responsável pela publicação**, e só ele
responde pela exatidão: confira cada linha na versão que será enviada. Se a
função for desligada ou mudar, refaça tudo antes de enviar.

## Segurança dos dados

| Pergunta | Resposta | Motivo |
|---|---|---|
| O app coleta ou compartilha algum dos tipos de dados exigidos? | Sim | Para o Google, coletar é enviar dados para fora do aparelho, mesmo que nós não os recebamos. |
| Os dados são criptografados em trânsito? | Sim | O envio usa só HTTPS. |
| O app permite criar conta? | Não | Não há conta do Habimetria. A Conta do Google já é do usuário. |
| Existe forma de pedir a exclusão dos dados? | Não | Nada fica conosco para excluir. O usuário apaga no celular e no Google Drive dele. |

### Tipos de dados a declarar

| Tipo | Coletado | Compartilhado | Obrigatório | Finalidade |
|---|---|---|---|---|
| Fotos e vídeos: `Fotos` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Arquivos e documentos: `Arquivos e documentos` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Local: `Local aproximado` e `Local exato` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Informações pessoais: `Nome`, `Endereço de e-mail`, `Endereço`, `Número de telefone` e `Outras informações` (CPF e registro profissional) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Atividade em apps: `Outro conteúdo gerado pelo usuário` (observações) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Identificadores do dispositivo e outros (código da chave deste celular) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |

Processamento temporário (só na memória): não, porque os arquivos ficam
guardados na conta do usuário.

### Por que esta resposta

- A ajuda do Google dispensa declarar o envio direto para o armazenamento do
  próprio usuário, como o Google Drive, quando o app nunca coleta nem acessa
  os dados, e avisa que isso depende de como o app foi feito.
- O Habimetria não encaixa com clareza: nós não recebemos nada, mas o app lê as
  fotos e monta o PDF que envia. Declarar é a resposta mais cautelosa. Declarar
  `Não` é defensável, com mais risco.
- `Compartilhado` é `Não` porque o envio parte de um toque do usuário, depois
  de uma tela que explica o que vai e para onde. O mesmo vale para o menu de
  compartilhamento do Android.

- Os quatro últimos grupos vão dentro do PDF: a localização das fotos, os dados
  preenchidos, as observações e o código da chave. O endereço também aparece no
  nome da pasta e do arquivo. O Google pede para declarar também um tipo que o
  app recolhe de propósito dentro de outro.

### Para o responsável confirmar

Confirme a tabela com a revisão jurídica. Se a primeira resposta mudar para
`Não`, nenhum tipo é declarado.

O e-mail da Conta do Google não entra: o app o recebe do Google, guarda só no
celular e não o envia. Confira também, no Google Play SDK Index, o que o
`play-services-auth` informa: não encontramos uma página do Google sobre ele.

A resposta deve combinar com a [política de privacidade](privacy_policy.md).

## Conteúdo do app

| Declaração | Resposta |
|---|---|
| Política de privacidade | `https://habimetria.comerc.app.br/privacidade/`, depois de [publicada](../site/README.md) |
| Anúncios | Não, o app não tem anúncios |
| Detalhes de login | Uma função opcional usa uma Conta do Google; o resto não pede acesso. Cole as [instruções em inglês](../reviewer_access.md) |
| Público-alvo | 18 anos ou mais |
| Atrai crianças sem querer? | Não |
| ID de publicidade | Não usa |
| App de notícias, governo, saúde ou serviços financeiros | Não |
| Localização em segundo plano | Não usa; só com o app aberto, no momento da foto |
| Serviço em primeiro plano | Não usa |
| Fotos e vídeos (`READ_MEDIA_*`) | Não pede |
| Compras no app | Não |

## Classificação de conteúdo

Categoria: utilitário, produtividade, comunicação ou outros. Violência, sexo,
linguagem imprópria, drogas e jogos de azar: não. Interação entre usuários:
não. Compartilha a localização atual com outros usuários: não. Compras
digitais: não.

## Ficha

- Categoria: Casa e decoração ou Produtividade
  [PREENCHER: escolha do responsável].
- E-mail de contato, obrigatório e público: [PREENCHER: e-mail].
- Site: opcional para a loja, mas o Google pede uma página inicial pública para
  a conexão com o Google Drive. Veja a
  [preparação](../google_drive_setup.md).
- Telefone: opcional.
