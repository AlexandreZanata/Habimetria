package vault.ui.settings

import vault.ui.account.EntryStrings

// What this build does with personal data, true in each combination.
// `withDrive`: this phone offers saving in the user's own Google Drive.
// `withAccount`: it offers the optional Conta do Habimetria.
object PrivacyStrings {
    fun title(withAccount: Boolean) = if (withAccount) "Suas vistorias ficam com você" else "Seus dados ficam com você"

    fun localOnly(withDrive: Boolean, withAccount: Boolean) = "Suas vistorias ficam neste celular. " + when {
        withDrive && withAccount ->
            "O aplicativo funciona sem internet e sem conta. Ele só usa a internet para salvar no seu Google Drive os relatórios " +
                "que você escolher e para a Conta do Habimetria, que é opcional. " +
                "O Habimetria não recebe suas vistorias, fotos nem endereços."
        withDrive ->
            "O aplicativo funciona sem internet e sem conta. " +
                "Ele só usa a internet para salvar no seu Google Drive os relatórios que você escolher. " +
                "O Habimetria não recebe suas fotos, endereços nem dados pessoais."
        withAccount ->
            "O aplicativo funciona sem internet e sem conta. Ele só usa a internet para a Conta do Habimetria, que é opcional. " +
                "Vistorias, fotos e endereços não são enviados para nenhum servidor."
        else ->
            "Esta versão não tem conta e não usa a internet: " +
                "fotos, endereços e dados pessoais não são enviados para nenhum servidor."
    }

    const val storedTitle = "O que o aplicativo guarda"
    const val stored =
        "Endereço do imóvel, cômodos, fotos, problemas, observações, documentos que você anexar, data e hora do celular e, " +
            "se você permitir, a localização de cada foto. Se a câmera do celular grava a posição nas imagens, ela também é guardada. " +
            "Nome, CPF, e-mail e telefone só são guardados se você preencher."

    const val sharedTitle = "O que sai do celular"
    fun shared(withDrive: Boolean, withAccount: Boolean) =
        (if (withAccount) "Das suas vistorias, só" else "Só") +
            " os arquivos que você compartilhar${if (withDrive) " ou salvar no seu Google Drive" else ""}. " +
            "O PDF mostra endereço, data, hora, localização das fotos e os dados que você preencheu. " +
            "Os arquivos para conferência (ZIP) levam também as fotos originais e todos os dados pessoais informados."

    const val driveTitle = "Se você usar o Google Drive"
    const val driveBody =
        "Vão para a sua Conta do Google o PDF e, se você quiser, as fotos originais, que podem ter o lugar gravado. " +
            "As pastas levam o endereço do imóvel no nome. O aplicativo só vê os arquivos que ele mesmo criou lá. " +
            "Neste aparelho ficam o identificador da conta, o e-mail quando disponível e a lista do que foi salvo. " +
            "Para tirar a permissão, abra Ajustes, toque em Google Drive e em Desconectar."

    const val accountTitle = "Se você entrar na Conta do Habimetria"
    const val accountBody =
        "${EntryStrings.onlyIdentifies} ${EntryStrings.whatIsStored} ${EntryStrings.googleLearns} " +
            "Neste celular ficam o acesso à conta, protegido e válido por até 30 dias, e o código sorteado. " +
            "Para sair ou excluir a conta, abra Ajustes e toque em Conta do Habimetria."

    const val policy = "Política de privacidade"
    const val policyBody = "Abre a página completa no navegador."

    fun noBrowser(url: String) = "Não há navegador para abrir a página neste celular. O endereço é $url"

    const val eraseTitle = "Como apagar"
    const val eraseBody =
        "Você pode excluir uma vistoria de cada vez ou apagar tudo aqui. Apagar o aplicativo também remove suas vistorias. " +
            "Não são apagadas as cópias que você já compartilhou nem as fotos que a câmera do celular tenha guardado na galeria."

    const val eraseDrive = "O que já está no seu Google Drive também continua lá. Para apagar, use o próprio Google Drive."

    const val eraseAccount =
        "Desinstalar o aplicativo ou apagar tudo aqui não exclui a Conta do Habimetria. Para isso, use antes Excluir conta, dentro dela."

    const val eraseAll = "Apagar todos os dados deste celular"
    const val confirmTitle = "Apagar todos os dados?"
    const val confirmBody =
        "Vistorias em andamento e concluídas, fotos, PDFs, imóveis, problemas, Meus dados e suas preferências " +
            "serão apagados deste celular. Não dá para desfazer."
    const val confirmCopies =
        "Se quiser guardar algo, compartilhe antes os PDFs. O que você já compartilhou não é apagado. " +
            "Continua no celular só a chave que identifica este aplicativo nos relatórios já enviados. Ela não guarda dados seus."
    const val understood = "Entendo que não será possível recuperar nada"
    const val confirm = "Apagar tudo"
    const val erasing = "Apagando…"
    const val erased = "Todos os dados foram apagados deste celular."
    const val googleNotTold =
        "Não deu para avisar o Google: para tirar a permissão, abra sua Conta do Google e remova o acesso do Habimetria."
    const val incomplete =
        "As vistorias foram apagadas, mas alguns arquivos ainda estão no celular. Toque em Apagar tudo de novo para terminar."
}
