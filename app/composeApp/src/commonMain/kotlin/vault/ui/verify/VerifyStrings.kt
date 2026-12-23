package vault.ui.verify

import vault.local.FileStatus
import vault.ui.Strings

// Text of the verification: the answer first, then what it does not say.
object VerifyStrings {
    const val receivedTitle = "Conferir um relatório recebido"
    const val receivedBody =
        "Escolha os arquivos para conferência (ZIP) que a outra pessoa enviou. Tudo é conferido neste celular, sem internet."
    const val receivedHelp =
        "Use o ZIP como ele chegou: se outro programa salvar o arquivo de novo, não dá para conferir. " +
            "Um PDF sozinho também não pode ser conferido aqui."
    const val choose = "Escolher arquivo ZIP"
    const val chooseAnother = "Conferir outro arquivo"
    const val localTitle = "Conferir este relatório"
    const val localBody = "Compara o PDF, as fotos e os dados guardados neste celular com o registro feito ao gerar o relatório."
    const val checking = "Conferindo os arquivos…"
    const val notGenerated = "O PDF desta vistoria ainda não foi gerado. Volte e toque em Gerar PDF."

    const val intactTitle = "Os arquivos estão como foram gerados"
    const val intactReceived = "O PDF, as fotos e os dados não mudaram desde que o relatório foi gerado."
    const val intactLocal = "O PDF, as fotos e os dados guardados neste celular não mudaram desde que o relatório foi gerado."
    const val changedTitle = "Os arquivos não estão como foram gerados"
    const val changedReceived = "Não use este relatório como referência. Peça o ZIP original a quem enviou."
    const val changedLocal =
        "A vistoria continua neste celular. Se você guardou uma cópia do PDF em outro lugar, use essa cópia."
    const val unreadableTitle = "Não deu para conferir"
    const val unreadableReceived =
        "O arquivo está danificado ou não foi feito pelo Habimetria. Peça o ZIP original a quem enviou."

    const val foundTitle = "O que encontramos"
    const val pdfMissing = "O PDF não está entre os arquivos."
    const val pdfChanged = "O PDF não é o mesmo que o aplicativo gerou."
    const val dataMissing = "Os dados da vistoria não estão entre os arquivos."
    const val dataChanged = "Os dados da vistoria foram alterados."
    const val photosChangedHere = "Uma ou mais fotos ou anexos foram alterados ou não estão mais neste celular."
    const val signatureFails = "A assinatura do aplicativo não corresponde aos arquivos."
    const val declarationsFail = "Uma declaração foi alterada, está faltando ou não pôde ser conferida."

    fun photosMissing(count: Int) =
        if (count == 1) "Falta 1 foto ou anexo." else "Faltam $count fotos ou anexos."

    fun photosChanged(count: Int) =
        if (count == 1) "1 foto ou anexo foi alterado." else "$count fotos ou anexos foram alterados."

    const val showsTitle = "O que esta conferência mostra"
    const val shows =
        "Se o PDF, as fotos e os dados mudaram depois que o relatório foi gerado, e se a assinatura do aplicativo corresponde a eles."
    const val limitsTitle = "O que ela não mostra"
    const val limits =
        "Quem é a pessoa que fez a vistoria, se as fotos retratam a situação real, nem se a outra parte concorda. " +
            "Data, hora e local são informados pelo aparelho. O aplicativo não certifica o documento."

    const val declarations = "Declarações sobre o relatório"

    fun file(name: String) = "Arquivo: $name"

    const val technicalDetails = "Detalhes técnicos"
    const val deviceCode = "Código do aparelho"
    const val expanded = "Aberto"
    const val collapsed = "Fechado"
    const val detailPdf = "PDF"
    const val detailData = "Dados da vistoria"
    const val detailReceipt = "Recibo do PDF"
    const val detailPhotos = "Fotos e anexos"
    const val detailSignature = "Assinatura do aplicativo"
    const val detailDeclarations = "Declarações"
    const val matches = "Confere"
    const val doesNotMatch = "Não confere"
    const val none = "Nenhuma"

    fun status(status: FileStatus): String = when (status) {
        FileStatus.OK -> matches
        FileStatus.MISSING -> "Faltando"
        FileStatus.MODIFIED -> "Alterado"
    }

    fun photoCounts(photos: PhotoCheck): String = when {
        photos.missing == 0 && photos.changed == 0 -> if (photos.intact) "${Strings.photos(photos.total)}: confere" else doesNotMatch
        else -> "${Strings.photos(photos.total)}, ${photos.missing} faltando, ${Strings.plural(photos.changed, "alterada", "alteradas")}"
    }

    fun declarationCount(count: Int) = Strings.plural(count, "conferida", "conferidas")
}
