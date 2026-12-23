package vault.ui.property

// Problems noticed after an Inspection was concluded.
object OccurrenceStrings {
    const val listBody =
        "Registre aqui o que aparecer depois de concluir a vistoria, como um vazamento. " +
            "A vistoria concluída e o PDF dela não mudam."
    const val empty = "Nenhum problema registrado depois da vistoria."
    const val new = "Novo problema"
    const val resume = "Continuar novo problema"

    const val formBody =
        "A vistoria concluída não muda. Este registro fica separado, com a data do seu celular, e não entra no PDF já gerado."
    const val textIsFinal = "Confira o texto: depois de salvo, ele não pode ser editado. Você pode acrescentar fotos ou excluir o registro."
    const val title = "O que aconteceu?"
    const val titleExample = "Exemplo: vazamento embaixo da pia"
    const val titleMissing = "Escreva o que aconteceu."
    const val details = "Detalhes (opcional)"
    const val saveAndPhotograph = "Salvar e tirar foto"
    const val saveOnly = "Salvar sem foto"
    const val saved = "Problema salvo neste celular"

    const val addPhoto = "Adicionar foto"
    const val addAnotherPhoto = "Adicionar outra foto"
    const val savingPhoto = "Salvando a foto…"
    const val photoSaved = "Foto salva neste celular"
    const val openPhoto = "Abrir foto"

    const val delete = "Excluir problema"
    const val deleteTitle = "Excluir problema?"
    const val deleting = "Excluindo…"
    const val deleted = "Problema excluído"

    fun deleteBody(photos: Int): String = when (photos) {
        0 -> "O registro será apagado deste celular."
        1 -> "O registro e a foto dele serão apagados deste celular."
        else -> "O registro e as $photos fotos dele serão apagados deste celular."
    } + " A vistoria concluída e o PDF não mudam. Não dá para desfazer."

    fun registeredOn(time: String?) = if (time == null) "Data não informada" else "Registrado em $time"

    fun photo(number: Int, total: Int, title: String) = "Foto $number de $total: $title"

    fun takenOn(time: String?) = if (time == null) "Data da foto não informada" else "Tirada em $time"
}
