package vault.ui.settings

import vault.local.ThemeMode

// The settings list and the two lists the user can edit.
object SettingsStrings {
    const val myData = "Meus dados"
    const val myDataSupporting = "Nome, contato e registro profissional para os relatórios."

    const val appearance = "Aparência"
    const val appearanceSupporting = "Vale só para o aplicativo. O PDF não muda."

    fun theme(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> "Sistema"
        ThemeMode.LIGHT -> "Claro"
        ThemeMode.DARK -> "Escuro"
    }

    const val lists = "Listas para suas vistorias"
    const val rooms = "Cômodos sugeridos"
    const val roomsSupporting = "Os nomes que aparecem para tocar ao começar uma vistoria."
    const val problems = "Tipos de problema"
    const val problemsSupporting = "As opções ao fotografar um problema."

    const val received = "Relatórios recebidos"
    const val verify = "Conferir um relatório recebido"
    const val verifySupporting = "Veja se os arquivos foram alterados depois de concluídos."

    const val yourReports = "Seus relatórios"

    const val account = "Conta"
    const val accountSupporting = "Entrar, criar conta e ver os aparelhos conectados."

    const val about = "Sobre o aplicativo"
    const val help = "Ajuda"
    const val privacy = "Privacidade"
    const val privacySupporting = "O que fica neste celular e como apagar."
    const val aboutApp = "Sobre"
    const val licenses = "Licenças"

    const val roomsBody =
        "Estes nomes aparecem como sugestão ao começar uma vistoria. Mudar a lista não altera vistorias que já existem."
    const val addRoom = "Adicionar cômodo"
    const val renameRoom = "Mudar o nome do cômodo"
    const val lastRoom = "Deixe pelo menos um cômodo na lista."
    const val originalRooms = "Voltar à lista original"
    const val useOriginalRooms = "Usar a original"
    const val originalRoomsTitle = "Voltar à lista original?"
    const val originalRoomsBody = "Os nomes que você adicionou ou mudou saem da lista de sugestões. As vistorias não mudam."
    const val originalRoomsDone = "Lista original de volta"

    fun editRoom(name: String) = "Mudar o nome de $name"

    fun removeRoom(name: String) = "Remover $name da lista"

    fun roomRemoved(name: String) = "$name saiu da lista"

    const val problemsBody =
        "Desligue os tipos que você não usa. Vistorias que já usaram um tipo continuam com o nome dele."
    const val lastProblem = "Pelo menos um tipo precisa ficar ligado."
    const val addProblem = "Adicionar tipo"
    const val problemName = "Nome do tipo"
    const val problemExample = "Exemplo: Cupim"
    const val problemMissing = "Dê um nome ao tipo de problema."
    const val problemTaken = "Já existe um tipo com esse nome. Ele pode estar desligado na lista."

    fun removeProblem(name: String) = "Remover o tipo $name"

    fun problemDeleted(name: String) = "Tipo $name removido"

    // Already used by some Inspection, so the name has to stay there.
    fun problemHidden(name: String) = "$name já foi usado em uma vistoria: ficou desligado, sem sair da lista"
}
