package vault.ui.compare

import vault.local.CompareTag

// Entry and exit side by side. The user says what changed; the app never
// says who is responsible.
object CompareStrings {
    const val heading = "Compare a entrada e a saída"
    const val notice =
        "Você decide o que marcar. As marcações ficam só no aplicativo e não entram no PDF. O aplicativo não aponta responsável."
    const val notLinked = "Esta saída não está ligada a uma vistoria de entrada, por isso não há o que comparar."
    const val noPairs = "Ainda não há fotos do mesmo ponto para comparar."
    const val noChanges = "Nenhuma mudança marcada."

    const val entry = "Entrada"
    const val exit = "Saída"
    const val noEntryPhoto = "Sem foto na entrada"
    const val noExitPhoto = "Sem foto na saída"

    fun all(count: Int) = "Todas ($count)"

    fun changed(count: Int) = "Só o que mudou ($count)"

    const val sideBySide = "Lado a lado"
    const val overlay = "Sobrepor"
    const val overlayNeedsBoth = "Para sobrepor, é preciso ter a foto dos dois lados."
    const val zoomIn = "Ampliar as fotos"
    const val zoomOut = "Reduzir as fotos"
    const val moreEntry = "Mais da entrada"
    const val moreExit = "Mais da saída"
    const val divider = "Divisão entre entrada e saída"

    const val question = "O que mudou aqui?"
    const val clearTag = "Limpar marcação"

    fun tag(tag: CompareTag): String = when (tag) {
        CompareTag.NO_CHANGE -> "Sem mudança"
        CompareTag.WEAR -> "Desgaste de uso"
        CompareTag.CHANGED -> "Mudou"
    }

    fun side(name: String, date: String?) = if (date == null) name else "$name · $date"

    fun place(room: String, shot: String) = "$room · $shot"

    fun photo(side: String, room: String, shot: String) = "$side, $room, $shot"

    fun dividerState(entryShare: Int) = "Entrada $entryShare%, saída ${100 - entryShare}%"
}
