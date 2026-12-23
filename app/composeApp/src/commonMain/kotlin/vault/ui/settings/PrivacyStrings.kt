package vault.ui.settings

// What this build does with personal data. The paragraphs about accounts
// and the internet are true only while HostedService.ORIGIN is null.
object PrivacyStrings {
    const val title = "Seus dados ficam com você"
    const val localOnly =
        "Suas vistorias ficam neste celular. Esta versão não tem conta e não usa a internet: " +
            "fotos, endereços e dados pessoais não são enviados para nenhum servidor."

    const val storedTitle = "O que o aplicativo guarda"
    const val stored =
        "Endereço do imóvel, cômodos, fotos, problemas, observações, documentos que você anexar, data e hora do celular e, " +
            "se você permitir, a localização de cada foto. Se a câmera do celular grava a posição nas imagens, ela também é guardada. " +
            "Nome, CPF, e-mail e telefone só são guardados se você preencher."

    const val sharedTitle = "O que sai do celular"
    const val shared =
        "Só os arquivos que você compartilhar. O PDF mostra endereço, data, hora, localização das fotos e os dados que você preencheu. " +
            "Os arquivos para conferência (ZIP) levam também as fotos originais e todos os dados pessoais informados."

    const val policy = "Política de privacidade"
    const val policyBody = "Abre a página completa no navegador."

    fun noBrowser(url: String) = "Não há navegador para abrir a página neste celular. O endereço é $url"

    const val eraseTitle = "Como apagar"
    const val eraseBody =
        "Você pode excluir uma vistoria de cada vez ou apagar tudo aqui. Desinstalar o aplicativo também apaga tudo. " +
            "Não são apagadas as cópias que você já compartilhou nem as fotos que a câmera do celular tenha guardado na galeria."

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
    const val incomplete =
        "As vistorias foram apagadas, mas alguns arquivos ainda estão no celular. Toque em Apagar tudo de novo para terminar."
}
