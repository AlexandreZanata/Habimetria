package vault.ui.concluded

import vault.ui.Strings

// Text of the result page.
object ConcludedStrings {
    const val title = "Vistoria concluída"
    const val bodyReady = "O PDF está pronto. Compartilhe com a outra parte e guarde uma cópia."
    const val bodyGenerating = "Estamos gerando o PDF. Pode sair desta tela, ele continua sendo feito."
    const val bodyMissing = "Falta gerar o PDF."
    const val bodyFailed = "O PDF não foi gerado. As fotos e os dados estão salvos."
    const val bodyUnavailable = "As fotos e os dados estão salvos. Não deu para ler o PDF agora."
    const val finishing = "Concluindo a vistoria…"
    const val finishingBody = "Leva alguns segundos. Nada se perde se você sair."

    fun concludedOn(time: String) = "Concluída em $time, pelo relógio do celular"

    fun page(page: Int, pages: Int) = "Página $page de $pages"

    const val cancelPdf = "Cancelar PDF"
    const val cancellingPdf = "Cancelando…"
    const val checkingPdf = "Conferindo o PDF…"
    const val generateAgain = "Gerar PDF outra vez"
    const val newVersionFailed = "A nova versão não foi gerada"
    const val previousStillValid = "O PDF anterior continua aqui e pode ser compartilhado."
    const val pdfProblem = "O PDF não está pronto"

    fun version(number: Int, date: String?) = if (date == null) "Versão $number" else "Versão $number, gerada em $date"

    const val keepCopy = "Guarde o PDF no e-mail ou na nuvem. Se você trocar ou perder o celular, as vistorias não vão junto."
    const val sharingIsNotAgreement = "Enviar o relatório não significa que a outra parte concordou com ele."

    const val nextSteps = "Próximos passos"
    const val startExitHelp = "No fim do aluguel, com as fotos da entrada ao lado."
    const val compare = "Comparar entrada e saída"
    const val compareHelp = "Veja os mesmos pontos, antes e depois."
    const val newProblem = "Registrar novo problema"
    const val newProblemHelp = "Fica separado. Esta vistoria e o PDF já gerado não mudam."
    const val photosAndProblems = "Ver fotos e problemas"

    fun photosHelp(photos: Int, problems: Int) =
        if (problems == 0) Strings.photos(photos) else "${Strings.photos(photos)}, ${Strings.problems(problems)}"

    const val technicalDocuments = "Documentos técnicos"
    const val sign = "Assinar o PDF fora do app"
    const val signHelp = "Certificado digital, Gov.br ou carimbo do tempo."
    const val signNeedsPdf = "Gere o PDF primeiro."
    const val responsibilityAltered =
        "O documento guardado neste celular foi alterado ou não está mais aqui. Use o arquivo original que você anexou."

    fun shareResponsibility(type: String) = "Compartilhar ${responsibilityLabel(type)}"

    const val photosHeading = "O que foi registrado"
    const val photosHeadingHelp = "Só para consulta. Uma vistoria concluída não muda."
    const val noPhotos = "Esta vistoria não tem fotos."
    const val roomWithoutPhotos = "Sem fotos neste cômodo."
}

// The council decides the name; a missing one keeps both.
internal fun responsibilityLabel(type: String): String = if (type == "ART" || type == "RRT") type else "ART/RRT"
