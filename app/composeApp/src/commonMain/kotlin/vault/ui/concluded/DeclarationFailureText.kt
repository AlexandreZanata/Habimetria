package vault.ui.concluded

import vault.ui.Strings

// Causes that the user can act on, from the certificate reader and from
// the declaration store. Anything else keeps the general message.
internal fun declarationFailureText(cause: Throwable): String {
    val message = cause.message.orEmpty()
    return messages.firstOrNull { (key, _) -> key in message }?.second
        ?: fileFailureText(cause, "${Strings.actionFailed} Nada foi registrado.")
}

// The first match wins: longer keys come before the ones they contain.
private val messages = listOf(
    "payload too large" to "O texto é longo demais. Escreva uma observação menor.",
    "RSA key too weak" to "Este certificado usa uma chave que o aplicativo não aceita. Use um certificado A1 atual.",
    "too large" to "Este arquivo é grande demais para ser um certificado A1. Escolha o arquivo .p12 ou .pfx.",
    "empty file" to "Este arquivo está vazio. Escolha o arquivo .p12 ou .pfx do certificado.",
    "invalid A1 file size" to "Este arquivo não é um certificado A1. Escolha o arquivo .p12 ou .pfx.",
    "A1 file or password invalid" to "A senha não confere ou o arquivo não é um certificado A1. Confira a senha e tente de novo.",
    "exactly one private key" to "Este arquivo tem mais de um certificado, ou nenhum que possa assinar. Exporte só o seu e tente de novo.",
    "end-entity certificate" to "Este certificado não é de uma pessoa ou empresa. Use o certificado A1 do titular.",
    "outside device validity" to "O certificado está fora do prazo de validade. Confira também a data deste celular.",
    "only P-256" to "Este certificado usa uma chave que o aplicativo não aceita. Use um certificado A1 atual.",
    "unsupported certificate key" to "Este certificado usa uma chave que o aplicativo não aceita. Use um certificado A1 atual.",
    "private key unavailable" to "Este arquivo não tem a chave para assinar. Exporte o certificado com a chave privada.",
    "report key unavailable" to "A chave que gerou este PDF não está mais neste celular. Não dá para registrar declarações nele.",
    "report verification failed" to
        "Os arquivos deste relatório foram alterados ou estão incompletos. A declaração não foi registrada.",
    "new report version" to "Esta versão do PDF é antiga e não aceita declarações. Gere o PDF outra vez.",
    "declaration limit" to "Este PDF já tem o máximo de 32 declarações.",
    "describe the disagreement" to DeclarationStrings.disagreementNeeded,
)
