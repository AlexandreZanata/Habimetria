package vault.ui.account

import vault.ui.Strings

// Which question the signed-out screen is asking.
enum class AccountMode { LOGIN, REGISTER, VERIFY, RECOVERY, RESET }

// The optional hosted account. Local work never depends on it.
object AccountStrings {
    const val unavailable = "Esta versão do aplicativo funciona sem conta. Suas vistorias ficam neste celular."
    const val body = "A conta é opcional. Suas vistorias continuam neste celular, com ou sem ela."
    const val connecting = "Abrindo sua conta…"
    const val working = "Aguarde…"

    const val email = "E-mail"
    const val password = "Senha"
    const val repeatPassword = "Repita a senha"
    const val passwordRule = "Use pelo menos 15 caracteres."
    const val proof = "Link ou código recebido por e-mail"

    const val resume = "Continuar com a conta salva"
    const val signOutHere = "Sair da conta neste celular"
    const val haveVerification = "Já recebi o código de verificação"
    const val haveRecovery = "Já recebi o código de recuperação"
    const val forgotten = "Esqueci minha senha"
    const val backToLogin = "Voltar para entrar"

    fun title(mode: AccountMode): String = when (mode) {
        AccountMode.LOGIN -> "Entrar"
        AccountMode.REGISTER -> "Criar conta"
        AccountMode.VERIFY -> "Verificar e-mail"
        AccountMode.RECOVERY -> "Recuperar senha"
        AccountMode.RESET -> "Definir nova senha"
    }

    fun submit(mode: AccountMode): String = when (mode) {
        AccountMode.LOGIN -> "Entrar"
        AccountMode.REGISTER, AccountMode.RECOVERY -> "Enviar instruções"
        AccountMode.VERIFY -> "Verificar e-mail"
        AccountMode.RESET -> "Alterar senha"
    }

    const val verificationSent = "Se o endereço puder receber o cadastro, enviaremos as instruções."
    const val verified = "E-mail verificado. Entre com sua senha."
    const val recoverySent = "Se a conta puder ser recuperada, enviaremos as instruções."
    const val passwordChanged = "Senha alterada. Entre novamente."

    const val signedOut = "Você saiu da conta."
    const val signedOutLocally = "A conta saiu deste celular. Não foi possível confirmar a saída no servidor."
    const val signOut = "Sair desta conta"

    const val myAccount = "Minha conta"
    const val devices = "Aparelhos conectados"
    const val noDevices = "Nenhum aparelho conectado."
    const val devicesNotLoaded = "Atualize para ver os aparelhos."
    const val refreshDevices = "Atualizar aparelhos"
    const val endSession = "Encerrar acesso"
    const val endSessionTitle = "Encerrar acesso deste aparelho?"

    fun endSessionBody(device: String) = "$device terá que entrar de novo. As vistorias guardadas nele não são apagadas."

    fun platform(code: String) = if (code == "android") "Android" else "iOS"

    fun lastUse(platform: String, date: String?) = if (date == null) platform else "$platform · último acesso em $date"

    const val forgetCredentials = "Apagar o acesso salvo neste celular"
    const val forgetTitle = "Apagar o acesso salvo?"
    const val forgetBody =
        "Você terá que entrar de novo, e a saída no servidor não será confirmada. Suas vistorias não são apagadas."
    const val credentialsForgotten = "Acesso salvo apagado. A saída no servidor não foi confirmada."

    fun error(code: String): String = when (code) {
        "authentication_required", "sign_in_required" -> "Não foi possível validar a conta. Confira os dados ou entre novamente."
        "already_connected" -> "Já existe uma conta salva. Continue com ela ou saia da conta."
        "origin_mismatch" -> "A conta salva é de outro serviço. Apague o acesso salvo neste celular e entre novamente."
        "invalid_request" -> "Confira os dados informados."
        "too_many_attempts" -> "Muitas tentativas. Espere um pouco antes de tentar de novo."
        "storage_locked" -> "Desbloqueie o celular para acessar sua conta."
        "storage_unavailable" -> "Não foi possível abrir o acesso salvo neste celular."
        "session_limit" -> "Limite de aparelhos atingido. Encerre o acesso de outro aparelho."
        "insecure_origin" -> unavailable
        else -> "Não foi possível falar com o serviço. ${Strings.actionFailed}"
    }
}
