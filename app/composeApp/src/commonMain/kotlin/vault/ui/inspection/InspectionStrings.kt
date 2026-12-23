package vault.ui.inspection

import vault.local.InspectionCard
import vault.local.JourneyStep
import vault.ui.Strings

// Text of the pieces that several screens share about one Inspection.
object InspectionStrings {
    const val propertyRemoved = "Imóvel removido"
    const val noRooms = "Falta escolher os cômodos"
    const val noPhotos = "Nenhuma foto ainda"
    const val readyToReview = "Fotos prontas. Falta revisar e finalizar."

    const val deleteTitle = "Excluir esta vistoria?"
    const val deleteAction = "Excluir vistoria"
    const val deleted = "Vistoria excluída"
    const val deleteDraft = "As fotos, os problemas e os dados desta vistoria serão apagados deste celular. Não dá para desfazer."
    const val deleteConcluded =
        "As fotos, os problemas e o PDF desta vistoria serão apagados deste celular. Não dá para desfazer. " +
            "Cópias que você já compartilhou não são apagadas."
    const val deleteAfterPdf = "Espere o PDF terminar ou cancele."
    const val deleting = "Excluindo…"
    const val deletingWaits = "Se um PDF estiver sendo gerado, a exclusão termina depois dele."
    const val deleteBlockedByExit = "Esta entrada tem uma vistoria de saída ligada a ela. Exclua a saída primeiro."

    const val exitTitle = "Vistoria de saída"
    const val exitStart = "Começar fotos"
    const val exitDecision = "Você decide o que marcar como mudança. O aplicativo não aponta responsável."

    const val generating = "Gerando PDF…"
    const val noReport = "O PDF desta vistoria ainda não foi gerado."
    const val alteredReport = "O PDF guardado neste celular foi alterado ou está incompleto. Abra a vistoria e gere o PDF outra vez."
    const val noPdfApp = "Nenhum aplicativo deste celular abre PDF. Compartilhe o arquivo para ver em outro lugar."

    fun exitBody(entryDate: String?): String {
        val entry = if (entryDate == null) "da entrada" else "da entrada, de $entryDate"
        return "Vamos usar os mesmos cômodos $entry. Você verá a foto antiga para repetir o mesmo ângulo."
    }

    fun options(label: String) = "Opções de $label"

    fun kindAndDate(kind: String, concludedOn: String?, startedOn: String?): String = when {
        concludedOn != null -> "${Strings.kind(kind)} · concluída em $concludedOn"
        startedOn != null -> "${Strings.kind(kind)} · iniciada em $startedOn"
        else -> Strings.kind(kind)
    }

    // Where a DRAFT stands, in words and without percentages.
    fun progress(card: InspectionCard): String = when {
        card.roomCount == 0 -> noRooms
        card.photoCount == 0 -> noPhotos
        card.step == JourneyStep.REVIEW -> readyToReview
        else -> "${Strings.photos(card.photoCount)} em ${Strings.rooms(card.roomCount)}. Ainda faltam algumas."
    }
}
