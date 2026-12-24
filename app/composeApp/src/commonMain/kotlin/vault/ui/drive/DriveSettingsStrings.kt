package vault.ui.drive

import vault.drive.DriveSettings

// Text of `Ajustes` > `Google Drive`, and what deleting on the phone says
// about the files that are already there.
object DriveSettingsStrings {
    const val connected = "Conectado"
    const val notConnected = "Não conectado"
    const val lostPermission = "Conecte de novo para enviar"
    const val lostPermissionTitle = "A permissão deixou de valer"
    const val lostPermissionBody =
        "O Google não aceitou o último envio. Conecte de novo a mesma conta para continuar. O que já foi salvo continua lá."
    const val connectedTitle = "Conectado ao Google Drive"
    const val connectedNow = "Google Drive conectado"
    const val accountUnknown = "O Google não informou o e-mail da conta."
    const val howToSave = "Para salvar um relatório, abra a vistoria concluída e toque em Salvar no Google Drive. Nada é enviado sem você pedir."

    fun account(email: String) = "Conta do Google: $email"

    fun state(settings: DriveSettings) = when {
        !settings.connected -> notConnected
        settings.lostPermission -> lostPermission
        else -> connected
    }

    const val openFolder = "Abrir pasta"
    const val openFolderHelp = "Veja ou apague no Google Drive o que já foi salvo."
    const val noFolder = "A pasta aparece depois do primeiro relatório salvo."
    const val wifiOnly = "Enviar só por Wi-Fi"
    const val wifiOnlyHelp = "Sem Wi-Fi, o envio espera."

    const val disconnect = "Desconectar"
    const val disconnectTitle = "Desconectar do Google Drive?"
    const val disconnectAgain =
        "O aplicativo deixa de mostrar o que já foi salvo. Se você conectar de novo, ele começa uma pasta nova, " +
            "porque o Google não mostra mais a antiga para ele."
    const val disconnecting = "Desconectando…"
    const val disconnected = "Google Drive desconectado"
    const val googleNotTold =
        "Este celular foi desconectado, mas não deu para avisar o Google. " +
            "Para tirar a permissão, abra sua Conta do Google e remova o acesso do Habimetria."

    const val staysThere =
        "Os arquivos que já estão no seu Google Drive continuam lá. O que ainda não foi enviado é cancelado."
    const val eraseDisconnects = "O aplicativo também é desconectado do Google Drive."
}
