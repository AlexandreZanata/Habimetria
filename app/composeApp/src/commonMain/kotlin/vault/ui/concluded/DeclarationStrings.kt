package vault.ui.concluded

import vault.local.DeclarationIntent

// Text for registering what somebody declares about a finished Report.
object DeclarationStrings {
    const val section = "Declarações"
    const val sectionHelp = "Registro opcional de quem recebeu, concorda ou discorda. Acompanha o ZIP e não muda o PDF."
    const val none = "Nenhuma declaração registrada."
    const val register = "Registrar declaração"
    const val notSupported =
        "Não deu para ler as declarações desta versão. Ela é antiga ou os arquivos dela mudaram. Gere o PDF outra vez para registrar uma declaração."

    const val heading = "Registrar uma declaração"
    const val body = "Compartilhar ou abrir o PDF não registra nada. Escolha o que está sendo declarado."
    const val name = "Nome de quem declara (opcional)"
    const val role = "Relação com o imóvel (opcional)"
    const val roleExample = "Exemplo: locatária"
    const val note = "Observação (opcional)"
    const val disagreement = "Descreva do que discorda"
    const val disagreementNeeded = "Escreva o motivo da discordância."

    const val certificateSwitch = "Assinar com certificado digital A1"
    const val certificateHelp = "Use o arquivo .p12 ou .pfx do certificado."
    const val certificateAbout =
        "A assinatura fica em um arquivo separado que acompanha o ZIP. Ela não é colocada dentro do PDF. O certificado e a senha não são guardados."
    const val chooseCertificate = "Escolher certificado"
    const val changeCertificate = "Trocar certificado"
    const val password = "Senha do certificado"
    const val showPassword = "Mostrar senha"
    const val hidePassword = "Ocultar senha"
    const val checkCertificate = "Conferir certificado"
    const val checkingCertificate = "Conferindo o certificado…"

    fun chosen(name: String) = "Arquivo: $name"

    fun holder(name: String) = "Certificado de $name"

    fun validity(from: String, until: String) = "Válido de $from a $until, pelo relógio do celular. O cancelamento só pode ser conferido com internet."

    const val withoutCertificate =
        "A declaração fica assinada pela chave deste celular. O nome é o que você escrever; isso não comprova que a pessoa participou."
    const val saving = "Registrando a declaração…"
    const val saved = "Declaração registrada"

    fun choice(intent: DeclarationIntent): String = when (intent) {
        DeclarationIntent.AUTHOR -> "Fiz a vistoria"
        DeclarationIntent.RECEIVED -> "Recebi o relatório"
        DeclarationIntent.AGREED -> "Concordo"
        DeclarationIntent.DISAGREED -> "Discordo"
    }

    fun acknowledge(intent: DeclarationIntent): String = when (intent) {
        DeclarationIntent.AUTHOR -> "Confirmo que quero registrar a autoria desta vistoria."
        DeclarationIntent.RECEIVED -> "Confirmo que quero registrar o recebimento deste relatório."
        DeclarationIntent.AGREED -> "Confirmo que quero registrar a concordância com este relatório."
        DeclarationIntent.DISAGREED -> "Confirmo que quero registrar a discordância deste relatório."
    }
}
