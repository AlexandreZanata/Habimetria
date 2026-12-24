package vault.ui.account

// Text of `Ajustes` > `Conta do Habimetria` for who is in, and of what goes
// wrong there. The account keeps no Inspection, and no word here may suggest
// that it does: docs/02-product/optional_account.md, "Words".
object AccountStrings {
    const val name = "Conta do Habimetria"
    const val unavailable = "Esta versão do aplicativo funciona sem conta. Suas vistorias ficam neste celular."

    // The second line of the row in `Ajustes`. Without a screen opened in
    // this process only the saved session is known, not whose it is.
    fun row(saved: Boolean, phase: AccountPhase): String = when {
        phase == AccountPhase.Ended -> EntryStrings.endedTitle
        !saved -> "Opcional. Só identifica você, não guarda vistorias."
        phase == AccountPhase.DeletionUnknown -> DeletionStrings.unknown
        else -> (phase as? AccountPhase.In)?.profile?.email ?: "Você entrou neste celular."
    }

    fun working(work: AccountWork) = when (work) {
        AccountWork.OPENING -> "Abrindo sua conta…"
        AccountWork.ASKING_GOOGLE -> "Esperando a resposta do Google…"
        AccountWork.ENTERING -> "Entrando…"
        AccountWork.LEAVING -> "Saindo da conta…"
        AccountWork.ENDING_ACCESS -> "Encerrando o acesso…"
        AccountWork.DELETING -> "Excluindo a conta…"
        AccountWork.CHECKING -> "Verificando…"
    }

    const val offline = "Sem internet agora. Você continua na sua conta."
    const val serviceDown =
        "O serviço da conta não respondeu como devia. Espere um pouco e tente de novo. Suas vistorias não são afetadas."
    const val tooManyTries = "Foram muitas tentativas. Espere alguns minutos e tente de novo. Suas vistorias não são afetadas."
    const val changedMeanwhile = "A conta mudou enquanto o aplicativo respondia. Tente de novo."
    const val phoneLocked = "Desbloqueie o celular para abrir a sua conta."

    const val phones = "Celulares em que você entrou"
    const val thisPhone = "Este celular"
    const val phonesNotLoaded = "Não deu para carregar a lista de celulares."
    const val endAccess = "Encerrar acesso"
    const val endAccessTitle = "Encerrar o acesso?"
    const val phoneGone = "Esse celular não está mais na lista."

    fun endAccessBody(phone: String) = "$phone vai precisar entrar de novo. As vistorias guardadas nele não são apagadas."

    fun accessEnded(phone: String) = "Acesso encerrado em $phone."

    fun platform(code: String) = if (code == "android") "Android" else "iOS"

    fun lastUse(platform: String, date: String?) = if (date == null) platform else "$platform · último acesso em $date"

    const val signOut = "Sair da conta"
    const val signedOut = "Você saiu da conta. Isso não exclui a conta."
    const val signedOutHereOnly =
        "Você saiu da conta neste celular, mas não deu para avisar o servidor. " +
            "Este celular ainda pode aparecer na lista da conta por até 30 dias."

    const val otherService =
        "O acesso salvo neste celular é de outro serviço. Apague esse acesso para poder entrar. Suas vistorias não são apagadas."
    const val unreadable =
        "Não deu para abrir o acesso salvo neste celular. Apague esse acesso para poder entrar de novo. Suas vistorias não são apagadas."
    const val forget = "Apagar o acesso salvo"
    const val forgetTitle = "Apagar o acesso salvo?"

    // Half of the dialog at 360 dp does not hold the label of the page.
    const val forgetConfirm = "Apagar acesso"
    const val forgetBody =
        "Este celular esquece a conta, e o servidor não é avisado. Isso não exclui a conta. Suas vistorias não são apagadas."
    const val forgotten = "Acesso salvo apagado. O servidor não foi avisado."
}
