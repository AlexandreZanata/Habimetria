package vault.ui.home

import vault.local.RecoveredPhoto
import vault.ui.Strings

object HomeStrings {
    const val firstTitle = "Registre como está o imóvel"
    const val firstBody = "Fotografe cada cômodo e receba um relatório em PDF para guardar e enviar."
    const val howTitle = "Como funciona"
    const val howProperty = "Diga qual é o imóvel"
    const val howPhotos = "Fotografe cômodo por cômodo"
    const val howReport = "Finalize e compartilhe o PDF"
    const val noAccount = "Não precisa de cadastro nem de internet. Suas vistorias ficam neste celular."

    const val drafts = "Em andamento"
    const val concluded = "Concluídas"
    const val showMore = "Mostrar mais"
    const val search = "Buscar por endereço"
    const val clearSearch = "Limpar busca"
    const val noResults = "Nenhuma vistoria com esse endereço."

    const val openInspection = "Abrir vistoria"
    const val importTitle = "Algumas fotos antigas não foram importadas"
    const val importBody =
        "Elas continuam guardadas neste celular e nada foi apagado. Não desinstale o aplicativo antes de resolver."

    fun missingTitle(count: Int) =
        if (count == 1) "Uma foto não está mais neste celular" else "$count fotos não estão mais neste celular"

    const val missingBody =
        "O arquivo pode ter sido apagado por outro programa. Se a vistoria ainda não foi concluída, apague essa foto e tire outra."

    // Said once, right after opening, wherever the user was.
    fun recovered(photos: List<RecoveredPhoto>): String? {
        val (saved, refused) = photos.partition { it.stored }
        return listOfNotNull(savedText(saved), refusedText(refused.size)).joinToString(" ").ifEmpty { null }
    }

    private fun savedText(photos: List<RecoveredPhoto>): String? {
        if (photos.isEmpty()) return null
        val rooms = photos.mapNotNull { it.roomLabel }.distinct()
        val where = if (rooms.isEmpty()) "" else " em ${Strings.joined(rooms)}"
        return "Recuperamos ${Strings.photos(photos.size)}$where."
    }

    private fun refusedText(count: Int): String? = when (count) {
        0 -> null
        1 -> "Uma foto tirada antes de fechar o aplicativo não pôde ser salva. Confira a vistoria e tire de novo."
        else -> "$count fotos tiradas antes de fechar o aplicativo não puderam ser salvas. Confira a vistoria e tire de novo."
    }
}
