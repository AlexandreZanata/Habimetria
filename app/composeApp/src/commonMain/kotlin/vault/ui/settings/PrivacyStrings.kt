package vault.ui.settings

// What this build does with personal data. The paragraphs about accounts
// and the internet are true only while HostedService.ORIGIN is null.
// `withDrive`: this phone offers saving in the user's own Google Drive.
object PrivacyStrings {
    const val title = "Seus dados ficam com você"
    fun localOnly(withDrive: Boolean) = if (withDrive) {
        "Suas vistorias ficam neste celular. O aplicativo funciona sem internet e sem conta. " +
            "Ele só usa a internet para salvar no seu Google Drive os relatórios que você escolher. " +
            "O Habimetria não recebe suas fotos, endereços nem dados pessoais."
    } else {
        "Suas vistorias ficam neste celular. Esta versão não tem conta e não usa a internet: " +
            "fotos, endereços e dados pessoais não são enviados para nenhum servidor."
    }

    const val storedTitle = "O que o aplicativo guarda"
    const val stored =
        "Endereço do imóvel, cômodos, fotos, problemas, observações, documentos que você anexar, data e hora do celular e, " +
            "se você permitir, a localização de cada foto. Se a câmera do celular grava a posição nas imagens, ela também é guardada. " +
            "Nome, CPF, e-mail e telefone só são guardados se você preencher."

    const val sharedTitle = "O que sai do celular"
    fun shared(withDrive: Boolean) =
        "Só os arquivos que você compartilhar${if (withDrive) " ou salvar no seu Google Drive" else ""}. " +
            "O PDF mostra endereço, data, hora, localização das fotos e os dados que você preencheu. " +
            "Os arquivos para conferência (ZIP) levam também as fotos originais e todos os dados pessoais informados."

    const val driveTitle = "Se você usar o Google Drive"
    const val driveBody =
        "Vão para a sua conta o PDF e, se você quiser, as fotos originais, que podem ter o lugar gravado. " +
            "As pastas levam o endereço do imóvel no nome. O aplicativo só vê os arquivos que ele mesmo criou lá. " +
            "Neste celular ficam o e-mail da conta e a lista do que foi salvo. " +
            "Para tirar a permissão, abra Ajustes, toque em Google Drive e em Desconectar."

    const val policy = "Política de privacidade"
    const val policyBody = "Abre a página completa no navegador."

    fun noBrowser(url: String) = "Não há navegador para abrir a página neste celular. O endereço é $url"

    const val eraseTitle = "Como apagar"
    const val eraseBody =
        "Você pode excluir uma vistoria de cada vez ou apagar tudo aqui. Desinstalar o aplicativo também apaga tudo. " +
            "Não são apagadas as cópias que você já compartilhou nem as fotos que a câmera do celular tenha guardado na galeria."

    const val eraseDrive = "O que já está no seu Google Drive também continua lá. Para apagar, use o próprio Google Drive."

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
    const val erased = "Todos os dados foram apagados deste celular"
    const val erasedGoogleNotTold =
        "Todos os dados foram apagados deste celular. Não deu para avisar o Google: " +
            "para tirar a permissão, abra sua Conta do Google e remova o acesso do Habimetria."
    const val incomplete =
        "As vistorias foram apagadas, mas alguns arquivos ainda estão no celular. Toque em Apagar tudo de novo para terminar."
}
