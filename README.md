# Habimetria

**Cada detalhe, documentado.** Vistorias e documentação de imóveis com captura fotográfica, lacre e relatórios verificáveis.

![Identidade visual Habimetria e exemplo conceitual da interface](assets/identidade-habimetria.png)

*A imagem apresenta a identidade visual e uma proposta de interface; não representa uma captura atual do aplicativo.*

## Recursos

- **Vistorias no celular:** quatro passos, com uma ação por vez: imóvel, fotos, revisão e relatório. O aplicativo mostra o que falta fotografar em cada cômodo.
- **Registro de detalhes:** adicione problemas por opções predefinidas e observações; revise as fotos antes de lacrar.
- **Entrada, saída e técnica:** a vistoria de saída repete os cômodos da entrada e compara as fotos lado a lado; a técnica leva dados profissionais e a ART/RRT.
- **Lacre e integridade:** a vistoria finalizada é imutável. O aplicativo calcula hashes e gera um manifesto para verificação; problemas notados depois ficam em um registro separado.
- **Relatórios e compartilhamento:** o PDF é gerado ao finalizar, com fotos e QR. Compartilhe pelo sistema ou exporte os arquivos para conferência em ZIP.
- **Dados sob controle:** exclua uma vistoria, um imóvel ou tudo o que está no celular. O aplicativo começa em Claro. Em Ajustes, escolha Sistema ou Escuro para mudar a aparência.
- **Trabalho local:** imóveis, capturas, lacre, PDF, comparação e verificação no dispositivo funcionam sem conta, sem assinatura e sem internet. Os horários locais são declarações do dispositivo, não horários certificados pelo servidor.
- **Google Drive, se você quiser:** salve um relatório concluído no seu próprio Google Drive, só o PDF ou com as fotos originais. Cada envio começa com um toque e vai direto do celular para a sua conta; nenhum servidor da Habimetria participa. Disponível em versões com a [preparação no Google](store/google_drive_setup.md).
- **Painel web e API:** área autenticada para administração e acesso autorizado a imóveis, vistorias e relatórios armazenados no servidor.
- **Conta opcional:** entre com a sua Conta do Google, só para se identificar; a conta não guarda vistorias. Veja os celulares em que você entrou, encerre um acesso ou exclua a conta no próprio aplicativo. Depende de um cliente Google por plataforma e de um servidor HTTPS [configurado](docs/04-backend/account_service.md).
- **Serviços futuros:** planos mensais para recursos hospedados, compras pelas lojas, backup e sincronização em servidores da Habimetria estão em desenvolvimento. Não há preço ou assinatura disponível para contratação neste repositório.

## Acesso e downloads

| Plataforma | Situação e acesso |
| --- | --- |
| Android | Código e build de desenvolvimento disponíveis. [Instruções de compilação](app/README.md#local-verification-linux). |
| iOS | [Projeto Xcode para iPhone e iPad](app/iosApp/README.md) com Swift e Kotlin/Native, a partir do iOS 16. A validação em aparelho e a distribuição pela Apple continuam pendentes. |
| Web | O painel é executado junto ao servidor; consulte a [configuração e as permissões](docs/04-backend/web_panel.md). Nenhum endereço público de produção está informado. |
| Código-fonte | [Baixar código](https://github.com/AlexandreZanata/Habimetria/archive/refs/heads/main.zip) ou consultar [releases](https://github.com/AlexandreZanata/Habimetria/releases). O desenvolvimento atual está na branch `dev`. |
| Google Play e App Store | Publicação ainda não confirmada; links de instalação serão adicionados quando estiverem disponíveis. |

## Interface e identidade

![Monograma e nome Habimetria](docs/05-mobile/assets/habimetria-logo.svg)

A interface usa o monograma H, verde pinho, marfim e tipografia Manrope. O fluxo prioriza fotos, informações claras e uso em dispositivos móveis. A imagem acima é um recurso de marca; capturas reais de telas poderão ser adicionadas após uma revisão que evite expor dados de imóveis ou usuários.

## Executar o projeto

```bash
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml up --build
# API: http://localhost:8080/healthz
```

Para compilar e testar o aplicativo, consulte o [guia do app](app/README.md). O painel web requer configuração de autenticação e permissões: veja o [guia do painel](docs/04-backend/web_panel.md). As configurações de desenvolvimento não representam uma implantação de produção.

## Arquitetura e documentação

- `app/` — aplicativo Kotlin Multiplatform e interface Compose.
- `backend/` — API, painel web, serviços Go e migrações.
- `infra/` — infraestrutura de desenvolvimento e testes, e a instalação da
  [conta opcional](infra/account/README.md) no servidor.
- `docs/` — contratos de produto, arquitetura e planejamento em inglês.

Consulte o [índice de documentação](docs/README.md), o [plano comercial](docs/06-roadmap/commercial/README.md) e o [progresso das etapas](docs/06-roadmap/commercial/progress.md). A direção comercial mantém as funções locais gratuitas e prevê mensalidades para serviços hospedados; o plano ainda está em execução.

Alterações seguem de `dev` para `main` por pull request, com os checks `backend` e `mobile-linux` exigidos pela [proteção da branch](https://github.com/AlexandreZanata/Habimetria/rules/26970165).

## Licença

Distribuído sob a [Habimetria Visible Attribution License 1.0](LICENSE). O uso, inclusive comercial, requer a atribuição visível ao sistema e ao criador. Componentes de terceiros mantêm suas próprias licenças e avisos.
