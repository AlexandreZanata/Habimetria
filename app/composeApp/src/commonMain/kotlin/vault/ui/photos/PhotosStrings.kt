package vault.ui.photos

import vault.local.CompareTag
import vault.local.ShotCategory
import vault.ui.Strings

// Text of the photo step, the viewer and the problem sheet.
object PhotosStrings {
    const val title = "Fotos"
    const val hubHelp = "Faça um cômodo de cada vez. As fotos ficam salvas neste celular."
    const val hubReady = "Todos os cômodos estão prontos. Falta revisar e finalizar."
    const val hubEmpty = "Adicione os cômodos que você vai fotografar."
    const val renameRoom = "Mudar o nome"
    const val moveUp = "Mover para cima"
    const val moveDown = "Mover para baixo"
    const val removeRoom = "Remover cômodo"
    const val roomRemoved = "Cômodo removido"
    const val reviewAction = "Revisar vistoria"
    const val reviewWithGaps = "Revisar assim mesmo"
    const val reportData = "Dados do relatório"
    const val reportDataHelp = "Você pode preencher agora ou antes de finalizar."

    const val noPhotos = "Nenhuma foto ainda"
    const val ready = "Pronto"
    const val nothingToPhotograph = "Nada para fotografar"

    const val shotMissing = "Falta fotografar"
    const val notApplicable = "Não tem neste cômodo"
    const val notHere = "Não tem aqui"
    const val photograph = "Fotografar"
    const val anotherPhoto = "Mais uma foto"
    const val photographProblem = "Foto de problema"
    const val waitingPhoto = "Aguardando a foto…"
    const val photoSaved = "Foto salva neste celular"
    const val photoSavedWithoutProblem = "Foto salva neste celular, sem problema marcado."
    const val sawProblem = "Viu algum problema nela?"
    const val registerProblem = "Registrar problema"
    const val retrySaving = "Tentar salvar de novo"

    const val roomProblems = "Problemas deste cômodo"
    const val photoWithoutProblem = "Foto sem problema marcado"
    const val tapToRegister = "Toque para dizer qual é o problema"

    const val entryLooked = "Na entrada estava assim"
    const val noEntryPhoto = "Sem foto na entrada"
    const val whatChanged = "O que mudou aqui?"

    const val locationTitle = "Incluir a localização nas fotos?"
    const val locationBody =
        "O relatório mostra o local informado pelo celular em cada foto. Você pode recusar e fotografar normalmente."
    const val allowLocation = "Permitir localização"
    const val notNow = "Agora não"

    const val problemTitle = "Qual é o problema?"
    const val editProblem = "Editar problema"
    const val removeProblem = "Remover problema"
    const val removeProblemTitle = "Remover este problema?"
    const val removeProblemBody = "O tipo e o detalhe serão apagados. A foto continua na vistoria."
    const val chooseType = "Escolha um tipo para salvar."
    const val detail = "Detalhe (opcional)"
    const val detailExample = "Ex.: risco perto da tomada"
    const val saveProblem = "Salvar problema"
    const val problemPhoto = "Foto do problema"

    const val previousPhoto = "Foto anterior"
    const val nextPhoto = "Próxima foto"
    const val rotate = "Girar"
    const val deletePhoto = "Apagar foto"
    const val deletePhotoTitle = "Apagar esta foto?"
    const val deletePhotoBody = "A foto e os problemas marcados nela serão apagados. Não dá para desfazer."
    const val noProblemInPhoto = "Nenhum problema marcado nesta foto."
    const val technicalDetails = "Detalhes técnicos"
    const val expanded = "aberto"
    const val collapsed = "fechado"
    const val zoomIn = "Ampliar"
    const val zoomOut = "Voltar ao tamanho normal"
    const val otherPhoto = "Outra foto"
    const val withoutRoom = "Sem cômodo"

    fun photographRoom(room: String) = "Fotografar $room"

    fun continueIn(room: String) = "Continuar em $room"

    fun goTo(room: String) = "Ir para $room"

    fun roomReady(room: String) = "Tudo pronto em $room"

    fun roomOptions(room: String) = "Opções de $room"

    fun photograph(shot: ShotCategory) = "Fotografar ${Strings.shot(shot).lowercase()}"

    fun anotherPhotoOf(shot: ShotCategory) = "${Strings.shot(shot)}: mais uma foto"

    fun notApplicableTo(shot: ShotCategory) = "$notHere: ${Strings.shot(shot).lowercase()}"

    // Short enough for half of a narrow phone.
    fun photoOf(shot: ShotCategory) = "Foto: ${Strings.shot(shot).lowercase()}"

    fun undoNotApplicable(shot: ShotCategory) = "${Strings.shot(shot)}: desfazer, tem neste cômodo"

    fun tip(shot: ShotCategory): String = when (shot) {
        ShotCategory.OVERVIEW -> "Fique na porta e mostre o cômodo inteiro."
        ShotCategory.WALLS -> "Uma foto de cada parede, se puder."
        ShotCategory.OPENINGS -> "Inclua fechaduras e vidros."
        ShotCategory.FLOOR -> "Procure riscos, manchas e peças soltas."
        ShotCategory.CEILING -> "Procure umidade e trincas."
    }

    fun tag(tag: CompareTag): String = when (tag) {
        CompareTag.NO_CHANGE -> "Sem mudança"
        CompareTag.WEAR -> "Desgaste de uso"
        CompareTag.CHANGED -> "Mudou"
    }

    fun removeRoomTitle(room: String) = "Remover $room?"

    const val removeEmptyRoom = "Este cômodo ainda não tem fotos. Você pode adicioná-lo de novo depois."
    const val removeCopiedRoom =
        "Este cômodo ainda não tem fotos. Se você adicioná-lo de novo depois, ele não terá mais as fotos da entrada para comparar."

    fun removeBlockedTitle(room: String, photos: Int) = "$room tem ${Strings.photos(photos)}"

    const val removeBlocked = "Para não perder nada por engano, apague antes as fotos deste cômodo. Toque em cada foto para ver a opção."

    const val openRoom = "Abrir cômodo"

    fun problemsSaved(labels: List<String>) =
        if (labels.size == 1) "Problema salvo: ${labels.single()}" else "Problemas salvos: ${Strings.joined(labels)}"

    fun entryPhoto(shot: ShotCategory) = "Ver a foto da entrada: ${Strings.shot(shot)}"

    fun position(number: Int, total: Int) = "$number de $total"

    // Spoken for every photo: where it is and what was marked on it.
    fun photo(room: String, shot: String, number: Int, total: Int, problems: List<String>): String {
        val place = "$room, $shot, foto $number de $total"
        return if (problems.isEmpty()) place else "$place, com problema: ${Strings.joined(problems)}"
    }

    fun shotOrOther(shot: ShotCategory?, hasProblem: Boolean): String = when {
        shot != null -> Strings.shot(shot)
        hasProblem -> problemPhoto
        else -> otherPhoto
    }
}
