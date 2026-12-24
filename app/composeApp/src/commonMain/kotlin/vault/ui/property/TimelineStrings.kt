package vault.ui.property

import vault.local.InspectionCard
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.ui.Strings
import vault.ui.inspection.InspectionStrings

// Kinds that belong to a rental and have a short name of their own.
internal val rentalKinds = setOf(KIND_ENTRY, KIND_EXIT)

// The history of one Property and the next thing to do in it.
object TimelineStrings {
    const val rental = "Aluguel"
    const val technical = "Vistorias técnicas"
    const val empty = "Este imóvel ainda não tem vistoria."
    const val comparison = "Comparação"
    const val comparisonReady = "Veja as fotos da entrada e da saída lado a lado."
    const val comparisonWaiting = "Aparece quando você fizer as fotos da saída."
    const val entryElsewhere = "Não está neste celular, por isso não há comparação."
    const val exitMissing = "Ainda não feita. Toque para fazer."
    const val exitAfterEntry = "Fica disponível quando a entrada for concluída."
    const val exitArchived = "Ainda não feita. Restaure o imóvel para fazer."
    const val newRental = "Novo aluguel neste imóvel"

    const val problems = "Problemas depois da vistoria"
    const val noProblems = "Viu algo novo depois de concluir? Registre aqui."

    // One rental needs no date to be told apart from the others.
    fun rentalTitle(entryDate: String?, exitDate: String?): String = when {
        entryDate != null -> "Aluguel com entrada em $entryDate"
        exitDate != null -> "Aluguel com saída em $exitDate"
        else -> rental
    }

    fun problemCount(count: Int) = Strings.plural(count, "problema registrado", "problemas registrados")

    fun drafted(card: InspectionCard) = "Em andamento. ${InspectionStrings.progress(card)}"

    fun concluded(date: String?, hasPdf: Boolean): String {
        val done = if (date == null) "Concluída" else "Concluída em $date"
        return if (hasPdf) done else "$done. Falta gerar o PDF."
    }

    fun continueDraft(kind: String) = "Continuar ${Strings.kindTitle(kind).lowercase()}"
}
