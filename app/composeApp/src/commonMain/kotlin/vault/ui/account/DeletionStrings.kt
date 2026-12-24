package vault.ui.account

// Text about erasing the account. The periods are those of
// docs/03-architecture/account_deletion.md, "What stays", and must be the
// same in the policy and on the public page.
object DeletionStrings {
    const val delete = "Excluir conta"
    const val title = "Excluir a Conta do Habimetria?"
    const val erased =
        "São apagados agora, no servidor: seu nome, seu e-mail, o identificador da sua Conta do Google e a lista de celulares. " +
            "Não dá para desfazer."
    const val staysTitle = "O que ainda fica"
    const val stays =
        "Os registros de acesso (data, hora e endereço IP, sem o seu nome) ficam por 6 meses, como a lei pede. " +
            "As cópias internas do servidor ainda podem ter o seu nome e o seu e-mail por até 30 dias. " +
            "Um código sorteado, com as datas de criação e de exclusão da conta e o histórico dela, sem nome nem e-mail, fica enquanto o serviço existir."
    const val notTouched = "Continuam como estão as vistorias deste celular, a conexão com o Google Drive e os arquivos que você salvou nele."

    const val done = "Sua Conta do Habimetria foi excluída. Suas vistorias continuam neste celular."
    const val notDone = "A conta não foi excluída e continua como estava. Se quiser, toque de novo em Excluir conta."

    const val unknown = "Não deu para confirmar a exclusão."
    const val unknownBody =
        "O pedido saiu deste celular, mas a resposta não chegou. Com internet, toque em Verificar para saber se a conta foi excluída."
    const val check = "Verificar"
    const val stillUnknown = "Ainda não deu para confirmar. Confira a internet, espere um pouco e toque em Verificar."
    const val ifCheckFails = "Se Verificar não funcionar, peça a exclusão na página abaixo e apague o acesso salvo neste celular."

    // The access is over too, so the two ways left are to enter again and the page.
    const val endedBefore =
        "A conta não foi excluída, e o acesso deste celular terminou. Para excluir, entre de novo e toque em Excluir conta."

    fun unprovable(page: String) =
        "Não deu para confirmar se a conta foi excluída, e o acesso deste celular terminou. " +
            "Para ter certeza, entre de novo e toque em Excluir conta, ou peça a exclusão em $page"

    fun hostedData(page: String) =
        "Esta conta tem imóveis guardados no servidor e não pode ser excluída por aqui. Peça a exclusão em $page"

    // For `Apagar todos os dados deste celular`, before it is confirmed.
    fun eraseKeepsAccount(page: String) =
        "Este celular também sai da Conta do Habimetria. Isso não exclui a conta. " +
            "Para excluir a conta, use antes Excluir conta, em Ajustes, Conta do Habimetria. Depois, entre de novo ou use a página $page"

    // The same, while a deletion has no answer: the phone forgets that it was asked.
    fun eraseForgetsRequest(page: String) =
        "Não deu para confirmar se a Conta do Habimetria foi excluída. Antes de apagar tudo, abra Ajustes, Conta do Habimetria, " +
            "e toque em Verificar. Depois, só dá para pedir a exclusão na página $page"

    const val serverNotTold =
        "Não deu para avisar o servidor da Conta do Habimetria: este celular pode aparecer na lista da conta por até 30 dias."
}
