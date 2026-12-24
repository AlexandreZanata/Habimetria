package vault.ui.settings

object AboutStrings {
    const val summary = "O Habimetria organiza e protege o registro da vistoria de um imóvel."

    const val doesTitle = "O que ele faz"
    fun does(withDrive: Boolean, withAccount: Boolean) = listOfNotNull(
        "Guia as fotos por cômodo, na entrada, na saída e na vistoria técnica.",
        "Mostra a entrada e a saída lado a lado.",
        "Gera um relatório em PDF para guardar e enviar.",
        "Bloqueia a vistoria concluída e permite conferir se os arquivos foram alterados.",
        "Funciona sem internet e sem conta.",
        "Salva o relatório no seu Google Drive, só quando você pedir. Isso usa a internet.".takeIf { withDrive },
        "Oferece uma conta opcional, que só identifica você. Ela também usa a internet.".takeIf { withAccount },
    )

    const val doesNotTitle = "O que ele não faz"
    val doesNot = listOf(
        "Não substitui contrato, laudo técnico nem orientação jurídica.",
        "Não analisa as fotos nem aponta responsável por danos.",
        "Não certifica data, hora e localização: elas são informadas pelo celular.",
        "Não confirma quem participou nem se a outra pessoa concorda.",
    )

    fun trademark(withDrive: Boolean, withAccount: Boolean): String? = when {
        withDrive && withAccount -> "Google e Google Drive são marcas da Google LLC."
        withDrive -> "Google Drive é uma marca da Google LLC."
        withAccount -> "Google é uma marca da Google LLC."
        else -> null
    }

    fun version(name: String) = "Versão $name"
}
