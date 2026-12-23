package vault.ui.verify

import okio.EOFException
import vault.local.ReportFailure
import vault.local.reportFailureOf

// Why a chosen file could not be opened, and what to ask for instead.
internal fun importFailureText(cause: Throwable): String {
    val message = cause.message.orEmpty()
    return when {
        reportFailureOf(cause) == ReportFailure.NO_SPACE -> NO_SPACE
        "too large" in message -> TOO_LARGE
        cause is EOFException || "checksum" in message || "empty file" in message -> DAMAGED
        REPACKED.any { it in message } -> REPACKED_ZIP
        FOREIGN.any { it in message } -> NOT_OURS
        else -> UNREADABLE
    }
}

// Messages of importPackageZip, which knows only the app's own ZIP.
private val REPACKED = listOf("compressed ZIP unsupported", "unsupported ZIP")
private val FOREIGN = listOf("invalid ZIP", "invalid or duplicate ZIP name", "incomplete package")

private const val NO_SPACE = "Falta espaço neste celular para abrir o arquivo. Libere espaço e escolha o arquivo outra vez."
private const val TOO_LARGE = "Este arquivo é grande demais. O limite é 512 MB."
private const val DAMAGED = "O arquivo está incompleto ou danificado. Peça que enviem o ZIP outra vez."
private const val REPACKED_ZIP =
    "Este ZIP não foi feito pelo Habimetria ou foi salvo de novo por outro programa. Peça o arquivo original e use-o como chegou."
private const val NOT_OURS = "Este arquivo não é um ZIP de conferência do Habimetria. Peça o arquivo original a quem enviou."
private const val UNREADABLE = "Não deu para abrir este arquivo. Baixe-o outra vez e escolha a cópia nova."
