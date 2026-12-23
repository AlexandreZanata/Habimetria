package vault.ui.verify

// Who issued a file is only ever known because the user compared a code.
object IssuerStrings {
    const val title = "Quem emitiu"
    const val unknown = "Emissor ainda não conhecido"
    const val unknownBody =
        "Qualquer pessoa pode gerar um relatório. Para saber de quem é este, compare o código do aparelho com quem enviou, " +
            "por telefone ou pessoalmente."
    const val knownBody = "Você já comparou o código deste aparelho. Isso não comprova a identidade civil de ninguém."
    const val certified = "O código deste aparelho veio com um certificado conferido. Isso não comprova a identidade civil de ninguém."

    fun known(label: String) = "Emissor conhecido: $label"

    const val compareAction = "Comparar código"
    const val compareTitle = "Comparar o código"
    const val compareDevice =
        "Peça a quem enviou que abra a vistoria no aplicativo dela, em Opções avançadas, Detalhes técnicos, " +
            "e leia o Código do aparelho. Confira todos os blocos."
    const val compareSigner = "Confira este código com quem assinou, por outro meio. Confira todos os blocos."
    const val nameLabel = "Nome para reconhecer depois"
    const val nameExample = "Exemplo: Imobiliária Central"
    const val compareConfirm = "Os códigos são iguais"
    const val saved = "Emissor marcado como conhecido"

    const val listTitle = "Emissores conhecidos"
    const val listBody = "Aparelhos e pessoas cujo código você já comparou."
    const val forgetTitle = "Deixar de reconhecer este emissor?"
    const val forgetAction = "Deixar de reconhecer"
    const val forgotten = "Emissor removido da lista"

    fun forget(label: String) = "Deixar de reconhecer $label"

    fun forgetBody(label: String) = "Os relatórios de $label voltam a aparecer como emissor não conhecido. Nenhum arquivo é apagado."

    fun since(date: String) = "Reconhecido desde $date"
}
