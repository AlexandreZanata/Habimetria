package vault.ui.drive

import vault.drive.DriveConnection
import vault.drive.DriveContents
import vault.drive.DriveProblem

// One thing the user can do about the copy of a Report.
internal enum class DriveAction { SAVE, CANCEL, OPEN, RETRY, RECONNECT, CONFIRM, SAVE_PDF_ONLY, VERIFY }

internal data class DriveAdvice(val text: String, val action: DriveAction)

internal fun accountChangeAdvice(contents: DriveContents, account: String?): DriveAdvice {
    val files = if (contents == DriveContents.PDF) "do PDF" else "do PDF e das fotos originais"
    val destination = account?.takeIf { it.isNotBlank() } ?: "a nova conta"
    return DriveAdvice("A Conta do Google mudou. Confirme o envio $files para $destination.", DriveAction.CONFIRM)
}

// Why the sending stopped and what helps. The same button is offered again
// only when pressing it can change the result.
internal fun problemAdvice(problem: DriveProblem, contents: DriveContents): DriveAdvice = when (problem) {
    DriveProblem.RECONNECT -> DriveAdvice(
        "O aplicativo está sem a permissão do Google para terminar este envio. Toque em Conectar de novo e confirme a conta.",
        DriveAction.RECONNECT,
    )
    DriveProblem.DRIVE_FULL -> DriveAdvice(
        "Seu Google Drive está sem espaço. Libere espaço nele e tente de novo.", DriveAction.RETRY,
    )
    DriveProblem.BLOCKED_BY_ADMIN -> DriveAdvice(
        "A empresa ou escola que cuida desta conta não deixa o aplicativo salvar no Google Drive. " +
            "Peça a liberação e tente de novo. Para usar outra conta, abra Ajustes, Google Drive, toque em Desconectar e conecte a outra.",
        DriveAction.RETRY,
    )
    DriveProblem.FILE_ALTERED -> fileAdvice(contents, "foi alterado")
    DriveProblem.FILE_MISSING -> fileAdvice(contents, "não está mais")
    DriveProblem.REFUSED_BY_GOOGLE -> DriveAdvice(
        "O Google não aceitou o envio. O PDF continua neste celular e pode ser compartilhado. Tente de novo mais tarde.",
        DriveAction.RETRY,
    )
}

// With photos in the list the PDF alone may still be fine, which only
// trying shows. Without them, checking the Report shows what happened to it.
private fun fileAdvice(contents: DriveContents, what: String): DriveAdvice = when (contents) {
    DriveContents.PDF_AND_PHOTOS -> DriveAdvice(
        "Um arquivo desta vistoria $what neste celular e não pode ser enviado. Tente salvar só o PDF.",
        DriveAction.SAVE_PDF_ONLY,
    )
    DriveContents.PDF -> DriveAdvice(
        "O PDF desta vistoria $what neste celular e não pode ser enviado. Confira o relatório para ver o que aconteceu.",
        DriveAction.VERIFY,
    )
}

internal enum class ConnectAction { CONNECT, TRY_AGAIN, WITHOUT_DRIVE }

internal data class ConnectAdvice(val text: String?, val action: ConnectAction)

// What Google answered, or null before asking. Part of the Report may be
// there from before, so no text says that nothing was sent. The Report can
// always be shared.
internal fun connectAdvice(answer: DriveConnection?): ConnectAdvice = when (answer) {
    null, DriveConnection.CONNECTED -> ConnectAdvice(null, ConnectAction.CONNECT)
    DriveConnection.REFUSED -> ConnectAdvice(
        "A permissão não foi dada. Sem ela, nada é enviado. O resto do aplicativo continua igual. " +
            "Se mudar de ideia, toque em Conectar.",
        ConnectAction.CONNECT,
    )
    DriveConnection.NOT_ENABLED -> ConnectAdvice(
        "Esta versão do aplicativo ainda não está habilitada para o Google Drive. Compartilhar o PDF funciona normalmente.",
        ConnectAction.WITHOUT_DRIVE,
    )
    DriveConnection.UNREACHABLE -> ConnectAdvice(
        "Não deu para falar com o Google agora. Confira a internet e tente de novo.", ConnectAction.TRY_AGAIN,
    )
}
