package vault.ui.review

import vault.local.CompareSummary
import vault.local.FinishStage
import vault.local.ReportFailure
import vault.local.RoomProgress
import vault.ui.Strings

internal object ReviewStrings {
    const val title = "Confira antes de finalizar"

    const val gaps = "Fotos que faltam"
    const val gapsHint = "Você pode finalizar mesmo assim."
    const val noGaps = "Todos os cômodos estão prontos"
    const val noPhotosInRoom = "Nenhuma foto ainda"

    const val problems = "Problemas registrados"
    const val noProblems = "Nenhum problema registrado."

    const val changes = "O que mudou desde a entrada"
    const val changesHint = "Essas marcações ficam só no aplicativo e não entram no PDF."
    const val compare = "Comparar com a entrada"

    const val reportData = "Dados do relatório"
    const val openReportData = "Conferir os dados"
    const val reportOptional = "Opcional. Aparecem no PDF."
    const val reportComplete = "Completo"
    const val reportBroken = "Não foi possível abrir"

    const val damaged = "Fotos que não podem ser usadas"
    const val damagedHint =
        "O arquivo destas fotos sumiu, está incompleto ou não abre. Apague cada uma e, se precisar, fotografe de novo no mesmo cômodo."
    const val withoutRoomHint = "Esta foto não pertence a nenhum cômodo. Apague-a para finalizar."
    const val openRoom = "Abrir cômodo"
    const val deletePhoto = "Apagar foto"

    const val finish = "Finalizar vistoria"
    const val noPhotos = "Tire pelo menos uma foto para finalizar."
    const val savingPhoto = "Aguarde: uma foto ainda está sendo salva."
    const val unsavedPhoto = "Uma foto ainda não entrou na vistoria. Salve-a antes de finalizar."
    const val savePhoto = "Tentar salvar a foto"
    const val unsavedData =
        "O que você escreveu nos dados do relatório ainda não foi salvo. Confira o espaço livre no celular e tente de novo."
    const val saveData = "Tentar salvar os dados"
    const val brokenData =
        "Os dados deste relatório não abriram, e sem eles não dá para finalizar. As fotos e os problemas continuam salvos. " +
            "Feche o aplicativo, abra de novo e volte aqui."
    const val tooManyPhotos = "Uma vistoria pode ter até 1.000 fotos. Apague as que você não precisa para finalizar."
    const val tooLarge = "As fotos juntas são grandes demais para um relatório só. Apague as que você não precisa para finalizar."
    const val chooseToDelete = "Escolher fotos para apagar"

    const val finishFailed = "A vistoria não foi finalizada"
    const val nothingLost = "Nada se perdeu: fotos, problemas e dados continuam salvos neste celular."
    const val blockedByData = "Falta completar ou corrigir os dados do relatório, listados abaixo."
    const val blockedByUnknownData = "Algum dado do relatório não foi aceito. Abra os dados do relatório, confira e tente de novo."
    const val blockedByPhotos = "Algumas fotos não podem ser usadas. Elas estão listadas abaixo."

    const val confirmTitle = "Finalizar a vistoria?"
    const val confirmAction = "Finalizar e gerar PDF"
    const val goBack = "Voltar e conferir"
    const val goBackToComplete = "Voltar e completar"
    const val address = "Endereço"
    const val responsible = "Responsável"
    const val date = "Data da vistoria"
    const val dateNow = "Não informada. O PDF mostra a data de hoje."
    const val content = "Vai para o PDF"
    const val seal =
        "Depois disso, não dá para adicionar, trocar ou apagar fotos, cômodos, problemas e dados desta vistoria. " +
            "Esse bloqueio se chama lacre e permite conferir se algo foi alterado."
    const val clock = "A data e a hora registradas são as do seu celular."

    fun completeData(count: Int) = "Completar dados ($count)"

    fun seeDamaged(count: Int) = "Ver fotos que não podem ser usadas ($count)"

    fun counts(photos: Int, problems: Int) = "${Strings.photos(photos)} · ${problemCount(problems)}"

    private fun problemCount(count: Int) = if (count == 0) "nenhum problema" else Strings.problems(count)

    fun missing(room: RoomProgress) = if (room.photoCount == 0) noPhotosInRoom else Strings.missing(room.missing)

    fun fieldsToCheck(count: Int) = Strings.plural(count, "campo para completar ou corrigir", "campos para completar ou corrigir")

    // "Ainda faltam: Banheiro (piso e teto) e Sala (nenhuma foto)."
    fun openGaps(rooms: List<RoomProgress>): String {
        val names = rooms.map { room ->
            val what = if (room.photoCount == 0) "nenhuma foto" else Strings.joined(room.missing.map { Strings.shot(it).lowercase() })
            "${room.room.label} ($what)"
        }
        return "Ainda faltam fotos: ${Strings.joined(names)}. Você pode finalizar mesmo assim."
    }

    fun photoOf(room: String?, sequence: Int) = if (room == null) "Foto $sequence, sem cômodo" else "Foto $sequence, $room"

    fun problemPhoto(label: String, room: String) = "Foto do problema: $label, $room"

    fun editProblem(label: String, room: String) = "Editar problema: $label, $room"

    fun removeProblem(label: String, room: String) = "Remover problema: $label, $room"

    fun changes(summary: CompareSummary): String {
        val marked = listOfNotNull(
            "${summary.changed} com mudança".takeIf { summary.changed > 0 },
            "${summary.wear} com desgaste de uso".takeIf { summary.wear > 0 },
        )
        val open = summary.pairs - summary.tagged
        return when {
            summary.pairs == 0 && marked.isEmpty() -> "Ainda não há fotos do mesmo ponto na entrada e na saída."
            marked.isEmpty() && open == 0 -> "Nenhuma mudança marcada."
            marked.isEmpty() -> "Nenhuma mudança marcada. ${toCompare(open)}"
            open == 0 -> "${Strings.joined(marked)}."
            else -> "${Strings.joined(marked)}. ${toCompare(open)}"
        }
    }

    private fun toCompare(count: Int) = if (count == 1) "Falta comparar 1 item." else "Falta comparar $count itens."

    fun working(stage: FinishStage): String = when (stage) {
        FinishStage.CHECKING -> "Conferindo as fotos e os dados…"
        FinishStage.SEALING -> "Finalizando a vistoria…"
        FinishStage.RENDERING -> "Vistoria finalizada. Gerando o PDF…"
    }

    fun failure(reason: ReportFailure): String {
        val advice = when (reason) {
            ReportFailure.NO_SPACE -> "Falta espaço no celular. Libere espaço e finalize de novo."
            ReportFailure.OUT_OF_MEMORY -> "O celular ficou sem memória. Feche outros aplicativos e finalize de novo."
            ReportFailure.PHOTO_MISSING -> "Uma foto ou um anexo não está mais neste celular. Confira as fotos e finalize de novo."
            ReportFailure.CANCELLED -> "A finalização foi interrompida. Você pode finalizar de novo."
            else -> "Tente de novo. Se acontecer outra vez, feche e abra o aplicativo."
        }
        return "$advice $nothingLost"
    }
}
