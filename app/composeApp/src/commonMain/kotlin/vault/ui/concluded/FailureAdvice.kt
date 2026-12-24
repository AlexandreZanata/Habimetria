package vault.ui.concluded

import vault.local.ReportFailure

internal enum class NextTry { SAME, NEW_VERSION, NONE }

// Why there is no PDF and what helps. A button is offered only when
// pressing it can change the result.
internal data class FailureAdvice(val text: String, val next: NextTry)

internal fun failureAdvice(reason: ReportFailure): FailureAdvice = when (reason) {
    ReportFailure.SIGNING_KEY_LOST -> FailureAdvice(
        "A chave que concluiu esta vistoria não está mais neste celular. Isso acontece quando o aplicativo é reinstalado ou os dados são " +
            "levados para outro aparelho. As fotos e os dados continuam aqui, mas um novo PDF não pode ser gerado.",
        NextTry.NONE,
    )
    ReportFailure.PHOTO_MISSING -> FailureAdvice(
        "Uma foto ou um anexo desta vistoria não está mais neste celular ou foi alterado. Sem ele, o PDF não pode ser gerado. " +
            "As outras fotos continuam aqui.",
        NextTry.NONE,
    )
    ReportFailure.NO_SPACE -> FailureAdvice(
        "Falta espaço no celular. As fotos e os dados estão salvos. Libere espaço e gere o PDF.", NextTry.SAME,
    )
    ReportFailure.OUT_OF_MEMORY -> FailureAdvice(
        "O celular ficou sem memória. As fotos e os dados estão salvos. Feche outros aplicativos e gere o PDF.", NextTry.SAME,
    )
    ReportFailure.REPORT_ALTERED -> FailureAdvice(
        "O PDF guardado neste celular foi alterado ou está incompleto e não será compartilhado. A vistoria continua salva. Gere uma nova versão.",
        NextTry.NEW_VERSION,
    )
    ReportFailure.CANCELLED -> FailureAdvice(
        "A geração do PDF foi interrompida. As fotos e os dados estão salvos.", NextTry.SAME,
    )
    ReportFailure.OTHER -> FailureAdvice(
        "O PDF não foi gerado. As fotos e os dados estão salvos. Tente de novo. Se acontecer outra vez, feche e abra o aplicativo.",
        NextTry.SAME,
    )
}
