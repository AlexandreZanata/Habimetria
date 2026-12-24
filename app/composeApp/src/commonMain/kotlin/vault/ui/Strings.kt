package vault.ui

import vault.local.JourneyStep
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.ShotCategory

// pt-BR text shared by more than one screen; each feature keeps its own
// strings beside it. Words follow docs/02-product/interface_vocabulary.md.
object Strings {
    const val appName = "Habimetria"

    const val inspections = "Vistorias"
    const val properties = "Imóveis"
    const val settings = "Ajustes"

    const val back = "Voltar"
    const val leave = "Sair"
    const val leaveDescription = "Sair e continuar depois. Tudo fica salvo."
    const val close = "Fechar"
    const val cancel = "Cancelar"
    const val confirm = "Confirmar"
    const val continueAction = "Continuar"
    const val save = "Salvar"
    const val add = "Adicionar"
    const val edit = "Editar"
    const val remove = "Remover"
    const val delete = "Excluir"
    const val undo = "Desfazer"
    const val tryAgain = "Tentar de novo"
    const val loading = "Carregando…"
    const val saving = "Salvando…"
    const val optional = "opcional"
    const val notInformed = "Não informar"
    const val concluded = "Concluída"

    const val newInspection = "Nova vistoria"
    const val sharePdf = "Compartilhar PDF"
    const val openPdf = "Abrir PDF"
    const val generatePdf = "Gerar PDF"
    const val shareTitle = "Compartilhar relatório"
    const val startExit = "Fazer vistoria de saída"
    const val photoNotFound = "Foto não encontrada"

    const val actionFailed = "Não deu certo agora. Tente de novo."
    const val recordMissing = "Este item não existe mais. Volte e atualize a lista."
    const val concludedLocked = "Esta vistoria já foi concluída e não pode mais ser alterada."

    fun chooseDate(label: String) = "Escolher data: $label"

    fun stepOf(number: Int, total: Int, name: String) = "Etapa $number de $total: $name"

    fun step(step: JourneyStep): String = when (step) {
        JourneyStep.PROPERTY -> "Imóvel"
        JourneyStep.PHOTOS -> "Fotos"
        JourneyStep.REVIEW -> "Revisão"
        JourneyStep.REPORT -> "Relatório"
    }

    fun stepDescription(step: JourneyStep, done: Boolean, active: Boolean): String {
        val state = if (active) "etapa atual" else if (done) "concluída, toque para voltar" else "ainda não disponível"
        return "Etapa ${step.ordinal + 1}, ${step(step)}: $state"
    }

    // Short name for badges and cards.
    fun kind(kind: String): String = when (kind) {
        KIND_ENTRY -> "Entrada"
        KIND_EXIT -> "Saída"
        else -> "Técnica"
    }

    fun kindTitle(kind: String): String = when (kind) {
        KIND_ENTRY -> "Vistoria de entrada"
        KIND_EXIT -> "Vistoria de saída"
        else -> "Vistoria técnica"
    }

    fun shot(category: ShotCategory): String = when (category) {
        ShotCategory.OVERVIEW -> "Visão geral"
        ShotCategory.WALLS -> "Paredes"
        ShotCategory.OPENINGS -> "Portas e janelas"
        ShotCategory.FLOOR -> "Piso"
        ShotCategory.CEILING -> "Teto"
    }

    fun photos(count: Int) = plural(count, "foto", "fotos")

    fun rooms(count: Int) = plural(count, "cômodo", "cômodos")

    fun problems(count: Int) = plural(count, "problema", "problemas")

    // "Faltam piso e teto", lower case inside a sentence.
    fun missing(categories: List<ShotCategory>): String {
        val names = joined(categories.map { shot(it).lowercase() })
        return if (categories.size == 1) "Falta $names" else "Faltam $names"
    }

    fun plural(count: Int, one: String, many: String) = "$count ${if (count == 1) one else many}"

    fun joined(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items.single()
        else -> items.dropLast(1).joinToString(", ") + " e " + items.last()
    }
}
