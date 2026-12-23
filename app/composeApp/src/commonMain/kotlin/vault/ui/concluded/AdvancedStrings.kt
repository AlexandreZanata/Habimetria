package vault.ui.concluded

// Text of "Opções avançadas".
object AdvancedStrings {
    const val title = "Opções avançadas"
    const val help = "Arquivos para conferência, declarações, versões e detalhes técnicos."

    const val zip = "Arquivos para conferência (ZIP)"
    const val zipHelp = "Para alguém conferir que nada mudou."
    const val zipTitle = "Compartilhar os arquivos para conferência?"
    const val zipConfirm = "Compartilhar ZIP"
    const val zipPurpose =
        "O ZIP serve para outra pessoa conferir, no Habimetria, que o PDF e as fotos não mudaram. Para só mostrar a vistoria, compartilhe o PDF."
    const val zipContents =
        "Ele leva as fotos originais, o PDF, o arquivo da ART/RRT, se houver, e todos os dados preenchidos no relatório, como nomes, contatos e local. Envie só para quem precisa conferir."
    const val zipFullCpf = "O CPF informado vai completo no ZIP, mesmo que apareça escondido no PDF."
    const val zipBusy = "Preparando o ZIP…"
    const val zipAltered =
        "Os arquivos guardados neste celular foram alterados ou estão incompletos. O ZIP não foi criado. Use Conferir este relatório para ver o que mudou."
    const val noSpace = "Falta espaço no celular. Libere espaço e tente de novo. Nada foi perdido."
    const val noMemory = "O celular ficou sem memória. Feche outros aplicativos e tente de novo. Nada foi perdido."

    const val verify = "Conferir este relatório"
    const val verifyHelp = "Compara os arquivos deste celular com o que foi gerado."

    const val again = "Gerar o PDF outra vez"
    const val againHelp = "Cria uma nova versão. A atual continua guardada."
    const val againTitle = "Gerar uma nova versão do PDF?"
    const val againConfirm = "Gerar nova versão"
    const val againBody =
        "O conteúdo da vistoria não muda. As versões já geradas continuam em Versões anteriores, com as declarações de cada uma."

    const val olderVersions = "Versões anteriores"
    const val zipOfVersion = "Compartilhar ZIP desta versão"
    const val versionAltered = "Esta versão foi alterada ou está incompleta neste celular. Use outra versão."

    const val deletePdf = "Excluir o arquivo PDF"
    const val deleteThisPdf = "Excluir este PDF"
    const val deleteTitle = "Excluir este PDF?"
    const val deleteConfirm = "Excluir PDF"
    const val deleteGoes =
        "Serão apagados deste celular o PDF, o recibo usado para conferi-lo, as declarações registradas nele e as cópias assinadas fora do app."
    const val deleteStays = "A vistoria e as fotos continuam aqui. Cópias que você já compartilhou não são apagadas. Não dá para desfazer."
    const val deleted = "PDF excluído"

    const val detailVersion = "Versão do PDF"
    const val detailGenerated = "PDF gerado em"
    const val detailPdf = "SHA-256 do PDF"
    const val detailData = "SHA-256 dos dados da vistoria"
    const val detailKeyPlace = "Onde fica a chave do aparelho"
    const val keyInHardware = "Na área protegida do aparelho"
    const val keyInApp = "Nos arquivos do aplicativo"
    const val detailFormat = "Formato dos dados"
}
