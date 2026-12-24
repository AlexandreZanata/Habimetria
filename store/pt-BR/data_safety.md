# Respostas para o Google Play Console

Proposta para a versão com vistorias locais e duas funções opcionais: a conta do
Habimetria e `Salvar no Google Drive`. **Quem responde ao formulário é o
responsável pela publicação**, e só ele responde pela exatidão: confira cada
linha na versão que será enviada. Se uma das funções for desligada ou mudar,
refaça tudo antes de enviar.

## Segurança dos dados

| Pergunta | Resposta | Motivo |
|---|---|---|
| O app coleta ou compartilha algum dos tipos de dados exigidos? | Sim | Para o Google, coletar é enviar dados para fora do aparelho, mesmo que nós não os recebamos. Os dados da conta chegam ao nosso servidor. |
| Os dados são criptografados em trânsito? | Sim | O envio usa só HTTPS. |
| O app permite criar conta? | Sim, ao entrar com o Google | A primeira entrada cria a conta do Habimetria. Para o Google, entrar com a conta de outro serviço também conta. |
| Endereço para excluir a conta | `https://habimetria.comerc.app.br/excluir-conta/` | A [página](account_deletion.md) precisa estar no ar antes do envio. |
| Existe forma de pedir a exclusão dos dados? | Sim | No app, na hora, e nessa página, por e-mail. |

O Google recusa versões novas quando há problema nas respostas sobre exclusão.

### Tipos de dados a declarar

| Tipo | Coletado | Compartilhado | Obrigatório | Finalidade |
|---|---|---|---|---|
| Fotos e vídeos: `Fotos` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Arquivos e documentos: `Arquivos e documentos` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Local: `Local aproximado` e `Local exato` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Informações pessoais: `Nome` e `Endereço de e-mail` | Sim | Não | Não, o usuário escolhe | Funcionalidade do app; Gerenciamento de contas |
| Informações pessoais: `IDs de usuários` (identificador da Conta do Google e código da conta do Habimetria) | Sim | Não | Não, o usuário escolhe | Gerenciamento de contas |
| Informações pessoais: `Endereço`, `Número de telefone` e `Outras informações` (CPF e registro profissional) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Atividade em apps: `Outro conteúdo gerado pelo usuário` (observações) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app |
| Identificadores do dispositivo e outros (código da chave deste celular; na conta, o código sorteado da instalação, a marca e o modelo do celular e o endereço IP) | Sim | Não | Não, o usuário escolhe | Funcionalidade do app; Gerenciamento de contas; Segurança, conformidade e prevenção de fraudes |

Processamento temporário (só na memória): não. Os arquivos ficam guardados no
Google Drive do usuário, e os dados da conta, no nosso servidor.

### Por que esta resposta

- A ajuda do Google dispensa declarar o envio direto para o armazenamento do
  próprio usuário, como o Google Drive, quando o app nunca coleta nem acessa
  os dados, e avisa que isso depende de como o app foi feito.
- O Habimetria não encaixa com clareza: nós não recebemos os arquivos, mas o app
  lê as fotos e monta o PDF que envia. Declarar é a resposta mais cautelosa. Não
  declarar esses arquivos é defensável, com mais risco.
- `Compartilhado` é `Não` porque o envio parte de um toque do usuário, depois
  de uma tela que explica o que vai e para onde. O mesmo vale para o menu de
  compartilhamento do Android. Na conta, a hospedagem e a Cloudflare trabalham
  para nós, e o Google não conta isso como compartilhar.
- Vão dentro do PDF a localização das fotos, os dados preenchidos, as observações
  e o código da chave. O endereço também aparece no nome da pasta e do arquivo.
  O Google pede para declarar também um tipo que o app recolhe de propósito
  dentro de outro.
- A conta é opcional para todos, em qualquer país: por isso `Obrigatório` é `Não`.
- O Google entende que tudo o que é declarado como coletado entra na exclusão da
  conta. As fotos, os arquivos, o local e os dados do relatório estão declarados
  só porque podem ir para o Google Drive do usuário: não ficam conosco, não fazem
  parte da conta e não são apagados com ela. A página de exclusão, a pergunta no
  app e a política dizem isso.

### Para o responsável confirmar

- Confirme a tabela com a revisão jurídica. Se ela preferir não declarar o envio
  ao Google Drive, continuam só o nome, o e-mail, os IDs de usuários e os
  identificadores do dispositivo.
- Em 23/12/2026 o formulário foi preenchido com esta tabela. A conta é criada com
  `OAuth`. O Google abre o endereço de exclusão na hora e recusa a etapa se a
  página não responder.
- A pergunta opcional sobre apagar dados sem excluir a conta ficou sem resposta. Com
  `Não`, a página pública diria que não existe forma de pedir a exclusão, e existe:
  no app, em `Ajustes`, `Privacidade`. `Sim` pede uma página só sobre isso.
- O envio do formulário depende de `Detalhes de login` e de `Público-alvo`. Os três
  foram enviados em 24/12/2026.
- O endereço IP e as datas de entrada e de uso não têm um tipo próprio. O IP foi
  posto nos identificadores. Para as datas, veja se a revisão quer declarar
  também `Interações no app`, com `Gerenciamento de contas`.
- O e-mail da conexão com o Google Drive fica só no celular. O da conta do
  Habimetria vai para o nosso servidor e por isso está na tabela.
- Confira, no Google Play SDK Index, o que informam as bibliotecas do Google que
  o app usa para entrar e para o Google Drive, como `play-services-auth`: não
  encontramos uma página do Google sobre ela.

A resposta deve combinar com a [política de privacidade](privacy_policy.md).

## Conteúdo do app

| Declaração | Resposta |
|---|---|
| Política de privacidade | `https://habimetria.comerc.app.br/privacidade/`, depois de [publicada](../site/README.md) |
| Anúncios | Não, o app não tem anúncios |
| Detalhes de login | Duas funções opcionais usam uma Conta do Google: a conta do Habimetria e o Google Drive. O resto não pede acesso. Cole as [instruções em inglês](../reviewer_access.md) e digite a Conta do Google da revisão só no Console |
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
  a entrada com o Google e o Google Drive. Veja a
  [preparação](../google_drive_setup.md).
- Telefone: opcional.
