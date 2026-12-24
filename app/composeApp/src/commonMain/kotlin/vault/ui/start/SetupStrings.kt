package vault.ui.start

import vault.local.KIND_TECHNICAL

// The sheet behind step 1 of an Inspection already started.
object SetupStrings {
    const val title = "Imóvel, tipo e cômodos"
    const val openProperty = "Abrir página do imóvel"
    const val kindSection = "Tipo da vistoria"
    const val exitKeepsKind =
        "Uma vistoria de saída não muda de tipo. Se foi engano, exclua esta vistoria na lista de Vistorias e comece outra."
    const val roomsSection = "Cômodos"
    const val roomsOrder = "Esta é a ordem em que eles aparecem no relatório."
    const val noRooms = "Nenhum cômodo ainda. Adicione o primeiro para começar as fotos."

    fun changeKind(target: String) =
        if (target == KIND_TECHNICAL) "Mudar para vistoria técnica" else "Mudar para vistoria de entrada"

    fun changeKindAction(target: String) = if (target == KIND_TECHNICAL) "Mudar para técnica" else "Mudar para entrada"

    fun changeKindTitle(target: String) = changeKind(target) + "?"

    const val kindKeeps = "Os cômodos, as fotos, os problemas e os dados que você já escreveu continuam."

    fun kindConsequence(target: String) = if (target == KIND_TECHNICAL) {
        "Para finalizar, será preciso completar os dados do responsável técnico e anexar o PDF da ART ou RRT. " +
            "Uma vistoria técnica não tem saída nem comparação."
    } else {
        "A ART ou RRT deixa de ser exigida, e depois você poderá fazer a vistoria de saída."
    }

    const val kindClears = "As declarações que você já marcou serão desmarcadas e precisarão ser confirmadas de novo."
}
