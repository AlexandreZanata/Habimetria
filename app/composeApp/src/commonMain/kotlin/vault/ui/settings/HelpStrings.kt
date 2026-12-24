package vault.ui.settings

import vault.ui.account.AccountStrings
import vault.ui.account.EntryStrings

internal class HelpTopic(val question: String, val answer: String)

internal class HelpSection(val title: String, val topics: List<HelpTopic>)

// Short answers to what people really ask. They describe the app as it is
// and never promise legal effect. `withDrive`: this phone offers saving in
// the user's own Google Drive. `withAccount`: it offers the optional account.
internal object HelpStrings {
    fun sections(withDrive: Boolean, withAccount: Boolean) = listOfNotNull(
        HelpSection(
            "Fazer a vistoria",
            listOf(
                HelpTopic(
                    "Como começo uma vistoria?",
                    "Toque em Nova vistoria. Diga que vistoria é, qual é o imóvel e quais cômodos ele tem. " +
                        "Depois fotografe um cômodo de cada vez, revise e finalize. " +
                        "Você pode sair quando quiser: tudo fica salvo e o botão Continuar volta para onde você parou.",
                ),
                HelpTopic(
                    "Como faço a vistoria de saída?",
                    "Abra o imóvel em Imóveis e toque em Fazer vistoria de saída. Os cômodos são os mesmos da entrada, " +
                        "e a foto antiga aparece para você repetir o ângulo. Se a entrada não está neste celular, " +
                        "toque em Nova vistoria e escolha Saída do imóvel. Nesse caso não há comparação.",
                ),
                HelpTopic(
                    "Por que o aplicativo pergunta sobre a localização?",
                    "Para o relatório mostrar onde cada foto foi tirada. É opcional: se você recusar, " +
                        "fotografa normalmente e o relatório diz que a localização não foi permitida. " +
                        "Para mudar depois, abra as permissões do Habimetria nos ajustes do celular. " +
                        "Algumas câmeras também gravam a posição dentro da imagem. Nesse caso ela aparece no relatório; " +
                        "para evitar, desligue essa opção no aplicativo da câmera.",
                ),
                HelpTopic(
                    "Sou arquiteto(a) ou engenheiro(a). O que muda?",
                    "Escolha Vistoria técnica. Ela pede o responsável com registro no CREA ou no CAU, o escopo, a análise e o PDF da " +
                        "ART ou do RRT, que é obrigatório para finalizar. O aplicativo guarda o documento que você anexar, " +
                        "mas não emite ART ou RRT nem consulta o conselho. " +
                        "Em Meus dados você deixa pronto o que se repete em todo relatório.",
                ),
            ),
        ),
        HelpSection(
            "Depois de finalizar",
            listOf(
                HelpTopic(
                    "O que é o lacre?",
                    "É o bloqueio feito ao finalizar. O aplicativo calcula um código a partir das fotos e dos dados. " +
                        "Se algo for alterado depois, a conferência mostra. O lacre é feito neste celular: " +
                        "não é registro em cartório, não confirma a data e não diz que a outra pessoa concorda.",
                ),
                HelpTopic(
                    "Posso mudar algo depois de finalizar?",
                    "Não. Fotos, cômodos, problemas e dados ficam como estavam. " +
                        "Se faltou algo importante, faça outra vistoria.",
                ),
                HelpTopic(
                    "Apareceu um problema depois de finalizar. E agora?",
                    "Abra a vistoria concluída e toque em Registrar novo problema. Você escreve o que aconteceu e tira fotos. " +
                        "O registro fica na página do imóvel, com a data do celular, e não entra no PDF que já existe.",
                ),
                HelpTopic(
                    "O que a outra pessoa precisa para conferir o PDF?",
                    "Para ler, só o PDF. Para conferir se algo foi alterado, ela precisa dos arquivos para conferência (ZIP), " +
                        "que você compartilha em Opções avançadas da vistoria concluída. No Habimetria dela, basta abrir " +
                        "Ajustes e tocar em Conferir um relatório recebido. O ZIP leva todos os dados pessoais informados.",
                ),
                HelpTopic(
                    "Enviar o relatório quer dizer que a outra pessoa concordou?",
                    "Não. Enviar é só enviar. O aplicativo não registra acordo nem aponta responsável.",
                ),
            ),
        ),
        HelpSection(
            "Seus arquivos",
            listOfNotNull(
                HelpTopic(
                    "Onde ficam minhas vistorias?",
                    if (withDrive) {
                        "Neste celular, dentro do aplicativo, que não as coloca na galeria e não envia nada sozinho. " +
                            "Depois de finalizar, guarde o relatório também no seu Google Drive ou no e-mail."
                    } else {
                        "Só neste celular, dentro do aplicativo, que não as coloca na galeria nem na internet. " +
                            "Depois de finalizar, guarde o PDF também no e-mail ou na nuvem."
                    },
                ),
                googleDrive.takeIf { withDrive },
                HelpTopic(
                    "Vou trocar de celular. O que faço?",
                    "As vistorias não vão junto. Antes de trocar, compartilhe o PDF de cada vistoria concluída e guarde fora do celular" +
                        (if (withDrive) ", ou salve no seu Google Drive. " else ". ") +
                        (if (withAccount) "Entrar na Conta do Habimetria no celular novo não traz as vistorias. " else "") +
                        "Desinstalar o aplicativo apaga tudo o que está neste celular. Para fazer a saída com as fotos antigas ao lado, " +
                        "você precisa do celular em que fez a entrada.",
                ),
                HelpTopic(
                    "Como apago uma vistoria?",
                    "Em Vistorias, toque nos três pontos do cartão e em Excluir vistoria. Se a entrada já tem uma saída, " +
                        "exclua a saída primeiro. Para apagar tudo de uma vez, abra Ajustes e Privacidade.",
                ),
            ),
        ),
        HelpSection("Sua conta", listOf(account(withDrive))).takeIf { withAccount },
    )

    private fun account(withDrive: Boolean) = HelpTopic(
        "Para que serve a ${AccountStrings.name}?",
        "${EntryStrings.onlyIdentifies} ${EntryStrings.whatFor} É opcional: sem ela, o aplicativo funciona do mesmo jeito. " +
            (if (withDrive) "Ela também não liga o Google Drive, que tem a sua própria conexão. " else "") +
            "Para entrar, sair ou excluir a conta, abra Ajustes e toque em ${AccountStrings.name}.",
    )

    // Also says how to stop it and how to delete what is there.
    private val googleDrive = HelpTopic(
        "Como funciona o Google Drive no aplicativo?",
        "É opcional e nada é enviado sem você pedir. Abra a vistoria concluída, toque em Salvar no Google Drive e escolha " +
            "só o PDF ou o PDF e as fotos originais. Os arquivos vão direto deste celular para a sua Conta do Google, na pasta Habimetria. " +
            "O Habimetria não recebe esses arquivos e o aplicativo não vê os outros que você tem lá. " +
            "Os arquivos servem para guardar e abrir em outro lugar: o aplicativo não traz a vistoria de volta a partir deles. " +
            "Para parar, abra Ajustes, toque em Google Drive e em Desconectar. " +
            "Para apagar o que já foi salvo, use o próprio Google Drive.",
    )
}
