package vault.ui.data

import vault.ui.Strings

internal object ReportDataStrings {
    const val title = "Dados do relatório"
    const val technicalBody = "O que você escreve fica salvo neste celular na hora. Você pode sair e continuar depois."
    const val rentalBody = "Tudo aqui é opcional e aparece no PDF. O que você escreve fica salvo neste celular na hora."
    const val unreadable =
        "Não foi possível abrir os dados deste relatório. As fotos e os problemas desta vistoria continuam salvos neste celular."

    const val complete = "Completo"
    const val opened = "aberta"
    const val closed = "fechada"
    const val moreFields = "Mais campos"
    const val moreFieldsHint = "Contrato, observações e tamanho das fotos"
    const val moreFieldsIdentifiedHint = "Contrato, empresa, contato, observações e tamanho das fotos"
    const val leftovers = "Outros campos preenchidos"
    const val leftoversBody = "Estes dados já estavam nesta vistoria e também fazem parte dela. Apague o que não quiser incluir."

    fun missing(count: Int) = if (count == 1) "Falta 1" else "Faltam $count"
    fun filled(count: Int) = Strings.plural(count, "campo preenchido", "campos preenchidos")
    fun optional(label: String) = "$label (${Strings.optional})"

    const val done = "Pronto"
    fun next(count: Int) = "Ir para o que falta ($count)"

    const val useSuggestion = "Usar texto sugerido"
    const val fillFromProfile = "Preencher campos vazios com Meus dados"
    const val filledFromProfile = "Campos vazios preenchidos com Meus dados"
    const val keepProfile = "Guardar em Meus dados para as próximas vistorias"
    const val keepProfileTechnical = "Guarda nome, título, empresa, conselho e contato neste celular. O CPF fica de fora."
    const val keepProfileRental = "Guarda nome, profissão, empresa e contato neste celular. O CPF fica de fora."

    const val identify = "Incluir minha identificação"
    const val identifyHint = "Desligado, o relatório sai sem seu nome e sem seu contato."
    const val contactTitle = "Contato no relatório"
    const val showCpfInPdf = "Mostrar CPF completo no PDF"
    const val cpfNotice =
        "O CPF vai completo nos arquivos para conferência (ZIP), mesmo quando aparece escondido no PDF."

    const val council = "Conselho"
    const val cau = "CAU (RRT)"
    const val crea = "CREA (ART)"

    fun document(type: String) = "PDF da $type"
    const val documentHelp = "Arquivo PDF de até 10 MB. É obrigatório para finalizar."
    const val chooseDocument = "Escolher PDF"
    const val replaceDocument = "Trocar PDF"
    const val removeDocument = "Remover PDF"
    const val documentRemoved = "PDF removido do relatório"
    const val attaching = "Anexando o PDF…"

    const val consult = "Registrar consulta a conselho ou norma"
    const val consultHint = "Opcional. Informe a fonte e a data juntas."

    const val photoSize = "Tamanho das fotos no PDF"
    const val photoStandard = "Padrão"
    const val photoLarge = "Ampliadas"

    const val declarationsNote =
        "São declarações suas. O aplicativo não consulta conselhos ou normas e não certifica identidade, registro ou conformidade."
    const val confirmAgain = "Os dados mudaram. Confirme de novo."
    const val needsDocument = "Disponível depois de anexar o PDF."

    fun confirmAgain(declarations: Collection<ReportDeclaration>) =
        "Você mudou os dados. Confirme de novo: ${Strings.joined(declarations.map(::declarationName))}."

    private fun declarationName(declaration: ReportDeclaration): String = when (declaration) {
        ReportDeclaration.RESPONSIBILITY -> "registro da ART/RRT"
        ReportDeclaration.ATTRIBUTIONS -> "habilitação e atribuições"
        ReportDeclaration.STANDARDS -> "revisão das normas"
        ReportDeclaration.AUTHOR -> "autoria e revisão dos dados"
    }

    // `type` is ART, RRT, or both until the council is chosen.
    fun declaration(declaration: ReportDeclaration, technical: Boolean, type: String): String = when (declaration) {
        ReportDeclaration.RESPONSIBILITY -> "Declaro que a $type anexada está registrada e corresponde a este serviço."
        ReportDeclaration.ATTRIBUTIONS -> "Declaro habilitação e atribuições para este serviço."
        ReportDeclaration.STANDARDS -> "Revisei as normas e exigências aplicáveis ao escopo e à localidade."
        ReportDeclaration.AUTHOR ->
            if (technical) "Confirmo minha autoria e a revisão dos dados." else "Confirmo que revisei estes dados."
    }

    const val notStored =
        "O que você escreveu por último ainda não foi salvo. Confira o espaço livre no celular e tente de novo."
    const val leaveAnyway = "Sair sem salvar esse dado"
    const val fix = "Corrigir"
    const val leaveBody = "O que você digitou aí se perde se você sair agora. Todo o resto já está salvo."

    fun leaveTitle(fields: List<String>) =
        if (fields.size == 1) "Um campo não foi salvo: ${fields.single()}" else "Campos não salvos: ${Strings.joined(fields)}"

    fun notSaved(fields: List<String>) =
        if (fields.size == 1) "Não foi salvo, porque está incompleto: ${fields.single()}."
        else "Não foram salvos, porque estão incompletos: ${Strings.joined(fields)}."

    // Only messages written by our own checks are recognized; anything
    // else gets a sentence that is always true.
    fun documentProblem(message: String?): String = when (message) {
        "responsibility document must be PDF" -> "Esse arquivo não é um PDF. Escolha outro."
        "file too large", "document too large" -> "O arquivo passa de 10 MB. Escolha um PDF menor."
        "empty file" -> "Esse arquivo está vazio. Escolha outro."
        else -> "O arquivo não foi anexado. Os outros dados continuam salvos. Escolha o PDF de novo."
    }
}
