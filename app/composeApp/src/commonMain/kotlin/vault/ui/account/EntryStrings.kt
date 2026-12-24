package vault.ui.account

// Text for who is out: what the account is, what it stores and why an entry
// did not work.
object EntryStrings {
    const val onlyIdentifies = "Hoje a conta só identifica você. Ela não guarda as suas vistorias."
    const val whatFor =
        "Com ela você vê em quais celulares entrou, encerra o acesso de cada um e, se pedir ajuda, o suporte sabe quem você é."
    const val whatIsStored =
        "O Habimetria guarda no servidor o seu nome, o seu e-mail e o identificador da sua Conta do Google, " +
            "a marca e o modelo do celular, um código sorteado desta instalação e a data, a hora e o endereço IP dos acessos."
    const val optional = "É opcional e só para maiores de 18 anos. Sem a conta, o aplicativo funciona do mesmo jeito."
    const val notDrive = "Entrar não salva relatórios no Google Drive. Ele é ligado à parte, em Ajustes, Google Drive."

    const val continueWithGoogle = "Continuar com o Google"
    const val noGoogleServices = "Este celular não tem os serviços do Google, por isso não dá para entrar na conta por aqui."

    // Who confirms the identity learns something too.
    const val googleLearns = "O Google confirma quem você é e fica sabendo que você entrou no Habimetria."

    const val terms = "Termos de uso"
    const val policy = "Política de privacidade"
    const val deletionPage = "Excluir uma conta"
    const val deletionPageBody = "Para quem saiu, perdeu o celular ou não consegue entrar."

    const val endedTitle = "Seu acesso terminou"
    const val endedBody =
        "Cada acesso vale por até 30 dias e também termina quando é encerrado em outro celular. " +
            "Isso não exclui a conta. Se ela já foi excluída, entrar de novo cria uma conta nova. " +
            "Suas vistorias continuam neste celular."

    const val closed = "Você não entrou na conta. Para tentar de novo, toque em Continuar com o Google."

    // Before Android 14 Google gives this same answer to most of its own failures.
    const val noGoogleAccount =
        "O Google não ofereceu nenhuma conta. Veja se há uma Conta do Google neste celular: abra os ajustes do celular, " +
            "procure Contas, toque em Adicionar conta e escolha Google. Se já houver uma, atualize o Google Play Services. " +
            "Depois volte aqui e tente de novo."
    const val outdatedServices =
        "O Google Play Services deste celular está desatualizado ou desligado. Atualize o Google Play Services e tente de novo."
    const val interrupted =
        "O Google não respondeu. Confira a internet e toque de novo em Continuar com o Google. Suas vistorias não são afetadas."
    const val googleUnavailable =
        "Não deu para abrir a tela do Google. Confira a internet, veja se o Google Play Services está atualizado, " +
            "reinicie o celular e tente de novo."
    const val refused = "Não deu para entrar com esta Conta do Google. Tente com outra Conta do Google."
    const val tooManyPhones = "Esta conta já está aberta em muitos celulares. Encerre o acesso de um deles e tente de novo."
    const val noNetwork =
        "O serviço da conta não respondeu, e você ainda não entrou. Confira a internet e toque de novo em Continuar com o Google."

    fun emailInUse(page: String) =
        "O e-mail desta Conta do Google já está em outra Conta do Habimetria. " +
            "Entre com a Conta do Google que você usou antes ou peça a exclusão da conta antiga em $page"
}
