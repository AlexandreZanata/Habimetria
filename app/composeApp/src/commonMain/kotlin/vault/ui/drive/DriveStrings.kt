package vault.ui.drive

// Text for saving a Report in the user's own Google Drive. `Salvo` is said
// only of what Google confirmed, and the name is always written in full.
object DriveStrings {
    const val name = "Google Drive"
    const val save = "Salvar no Google Drive"
    const val offer = "Guarde este relatório também no seu Google Drive."
    const val offerWhy = "As vistorias ficam só neste celular. Se você trocar ou perder o aparelho, elas não vão junto."
    const val otherFiles =
        "Já existem arquivos desta vistoria no seu Google Drive, mas esta versão do PDF ainda não foi salva lá."
    const val cancelSending = "Cancelar envio"
    const val sending = "Copiando para o seu Google Drive…"
    const val open = "Abrir no Google Drive"
    const val savedPdf = "Foi salvo o PDF."
    const val savedAll = "Foram salvos o PDF e as fotos originais."
    const val addPhotos = "Salvar também as fotos originais"
    const val stopped = "O envio para o Google Drive parou."
    const val reconnect = "Conectar de novo"
    const val savePdfOnly = "Salvar só o PDF"

    // It also waits with a signal, when Google does not answer.
    fun waiting(wifiOnly: Boolean) = "Na fila. Será enviado quando houver ${if (wifiOnly) "Wi-Fi" else "conexão com o Google"}."

    // Names the file being sent now, not the ones already there.
    fun sendingFile(sent: Int, total: Int) = "Enviando ${(sent + 1).coerceAtMost(total)} de $total"

    fun saved(time: String?) = if (time == null) "Salvo no Google Drive" else "Salvo no Google Drive em $time"

    fun noApp(link: String) = "Nenhum aplicativo deste celular abre o Google Drive. O endereço é $link"

    const val connect = "Conectar"
    const val whatIsSaved =
        "O aplicativo cria a pasta Habimetria no seu Google Drive e guarda nela só os relatórios que você escolher: " +
            "o PDF e, se você quiser, as fotos originais. As pastas levam o endereço do imóvel no nome."
    const val onlyItsFiles = "O aplicativo só vê os arquivos que ele mesmo criou, nunca o resto do seu Google Drive."
    const val nothingToUs =
        "Os arquivos vão direto deste celular para a sua Conta do Google. O Habimetria não recebe esses arquivos. " +
            "O e-mail dessa conta fica guardado neste celular, para você saber qual é e para o envio ir sempre para ela."
    const val googleAsks = "Ao tocar em Conectar, o Google pede que você escolha a conta e confirme."
    const val waitingGoogle = "Esperando a resposta do Google…"
    const val interrupted = "O aplicativo foi fechado enquanto o Google respondia. Toque em Conectar para continuar de onde parou."
    const val goToInspections = "Ir para Vistorias"

    const val chooseTitle = "O que salvar no Google Drive?"
    const val onlyPdf = "Só o PDF"
    const val pdfAndPhotos = "PDF e fotos originais"
    const val onlyPdfHelp = "O PDF é o mesmo arquivo que você compartilha."
    const val placeInPhotos =
        "As fotos originais podem levar gravado o lugar onde foram tiradas. Quem receber o arquivo pode ver."
    const val leavesLater = "Sem internet agora, o envio espera e sai sozinho depois."
    const val leavesOnWifi = "O envio só acontece no Wi-Fi."
    const val mobileData = "As fotos podem gastar seus dados móveis. Para evitar, ligue Enviar só por Wi-Fi em Ajustes, Google Drive."
}
