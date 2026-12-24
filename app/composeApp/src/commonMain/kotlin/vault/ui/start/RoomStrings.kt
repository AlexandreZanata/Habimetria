package vault.ui.start

// Naming Rooms, in the wizard and in a DRAFT.
object RoomStrings {
    const val addTitle = "Adicionar cômodo"
    const val renameTitle = "Mudar o nome do cômodo"
    const val nameLabel = "Nome do cômodo"
    const val nameExample = "Exemplo: Quarto do casal, Lavabo"

    fun use(name: String) = "Usar $name"

    fun addNamed(label: String) = "Adicionar $label"

    fun rename(label: String) = "Mudar o nome de $label"

    fun remove(label: String) = "Remover $label"

    fun problem(problem: RoomNameProblem): String = when (problem) {
        RoomNameProblem.Empty -> "Dê um nome ao cômodo."
        RoomNameProblem.TooLong -> "Esse nome é muito longo. Use um mais curto."
        is RoomNameProblem.Taken -> "Já existe um cômodo com esse nome."
    }
}
