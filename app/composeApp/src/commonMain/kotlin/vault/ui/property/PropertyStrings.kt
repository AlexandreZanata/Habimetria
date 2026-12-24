package vault.ui.property

import vault.ui.Strings

// The list of Properties and one Property page. Removal and cover have
// their text here too; later problems have their own file.
object PropertyStrings {
    const val active = "Ativos"
    const val archivedFilter = "Arquivados"
    const val search = "Buscar por nome ou endereço"
    const val clearSearch = "Limpar busca"
    const val noResults = "Nenhum imóvel com esse nome ou endereço."
    const val emptyTitle = "Nenhum imóvel ainda"
    const val emptyBody = "O endereço é cadastrado quando você começa a primeira vistoria dele."
    const val allArchived = "Todos os seus imóveis estão arquivados."

    const val noInspections = "Nenhuma vistoria ainda"

    fun inProgress(kind: String) = "${Strings.kindTitle(kind)} em andamento"

    fun inProgress(count: Int) = "$count vistorias em andamento"

    // "Entrada concluída em 12/01/2026"
    fun concluded(kind: String, date: String?): String {
        val name = if (kind in rentalKinds) Strings.kind(kind) else Strings.kindTitle(kind)
        return if (date == null) "$name concluída" else "$name concluída em $date"
    }

    const val archivedTitle = "Imóvel arquivado"
    const val archivedNote =
        "As vistorias, as fotos e os PDFs continuam guardados neste celular. Restaure o imóvel para começar outra vistoria."

    const val coverDescription = "Foto de capa do imóvel"
    const val chooseCover = "Escolher foto de capa"
    const val changeCover = "Trocar foto de capa"
    const val removeCover = "Remover foto"
    const val removeCoverTitle = "Remover a foto de capa?"
    const val removeCoverBody = "Ela sai deste aplicativo. As fotos das vistorias não mudam."
    const val coverFailed = "Não deu para usar esse arquivo. A capa não mudou. Escolha outra imagem, de até 50 MB."

    const val options = "Opções do imóvel"
    const val editData = "Editar nome e endereço"
    const val dataTitle = "Nome e endereço"
    const val unsaved = "Há alterações que ainda não foram salvas."
    const val discard = "Descartar alterações"
    const val nickname = "Nome para identificar (${Strings.optional})"
    const val nicknameExample = "Exemplo: Casa da praia"
    const val concludedKeepAddress = "Nos PDFs das vistorias já concluídas continua o endereço de quando elas foram finalizadas."
    const val dataSaved = "Nome e endereço salvos"

    const val archive = "Arquivar imóvel"
    const val archiveSupporting = "Sai da lista de ativos. Nada é apagado."
    const val archiveTitle = "Arquivar imóvel?"
    const val archiveBody =
        "Ele sai da lista de imóveis ativos. As vistorias, as fotos e os PDFs continuam guardados neste celular, " +
            "e você pode restaurar o imóvel quando quiser."
    const val archiveConfirm = "Arquivar"
    const val archivedDone = "Imóvel arquivado"
    const val restore = "Restaurar imóvel"
    const val restoredDone = "Imóvel restaurado"

    const val delete = "Excluir imóvel"
    const val deleteTitle = "Excluir imóvel?"
    const val deleteBody = "Não há vistorias neste imóvel. O endereço, o nome e a foto de capa serão apagados deste celular. Não dá para desfazer."
    const val deletedDone = "Imóvel excluído"
    const val deleteRefused = "Este imóvel recebeu novos registros e não foi excluído."

    fun deleteFirst(inspections: Int, problems: Int): String {
        val records = listOfNotNull(
            Strings.plural(inspections, "vistoria", "vistorias").takeIf { inspections > 0 },
            Strings.problems(problems).takeIf { problems > 0 },
        )
        return "Para excluir o imóvel, exclua antes o que foi registrado nele: ${records.joinToString(" e ")}."
    }

    const val keptByAccount = "Não pode ser excluído porque está ligado a uma conta. Você pode arquivar o imóvel."
    const val keptByRental = "Não pode ser excluído porque tem um aluguel registrado. Você pode arquivar o imóvel."
}
