package vault.ui.concluded

import vault.local.EXTERNAL_METHOD_GOVBR
import vault.local.EXTERNAL_METHOD_PADES
import vault.local.EXTERNAL_METHOD_TIMESTAMP

internal val SIGNING_METHODS = listOf(EXTERNAL_METHOD_PADES, EXTERNAL_METHOD_GOVBR, EXTERNAL_METHOD_TIMESTAMP)

// Signing happens in another program or site; here it is only explained,
// and the signed copy is kept.
object SigningStrings {
    const val heading = "Assinar o PDF fora do app"
    const val body = "A assinatura é feita em outro programa ou site, em uma cópia. O PDF original continua guardado aqui sem mudar."
    const val methodQuestion = "Como você vai assinar?"
    const val shareToSign = "Compartilhar PDF para assinar"
    const val register = "Guardar o PDF assinado"
    const val replace = "Guardar outro PDF assinado"
    const val replaces = "O arquivo que já está guardado para este tipo de assinatura será substituído."
    const val acknowledge = "Assinei uma cópia deste PDF fora do app e sei que a assinatura não é conferida aqui."
    const val saving = "Guardando o arquivo…"
    const val saved = "PDF assinado guardado"
    const val copies = "Cópias guardadas"
    const val shareCopy = "Compartilhar cópia assinada"
    const val notVerified = "A assinatura não foi conferida neste celular. Confira em validar.iti.gov.br."
    const val originalChanged = "O PDF original desta versão mudou ou não está mais neste celular. Esta cópia continua guardada."
    const val copyDamaged = "Este arquivo está danificado neste celular. Guarde a cópia assinada outra vez."

    fun method(method: String): String = when (method) {
        EXTERNAL_METHOD_PADES -> "Certificado digital"
        EXTERNAL_METHOD_GOVBR -> "Gov.br"
        else -> "Carimbo do tempo"
    }

    fun stepsOf(method: String): List<String> = when (method) {
        EXTERNAL_METHOD_PADES -> listOf(
            "Compartilhe o PDF com o computador ou o aplicativo onde está o seu certificado ICP-Brasil.",
            "Assine em um programa compatível com o padrão PAdES e salve a cópia assinada.",
            "Confira a cópia em validar.iti.gov.br.",
            "Volte aqui e guarde o PDF assinado.",
        )
        EXTERNAL_METHOD_GOVBR -> listOf(
            "É preciso ter conta Gov.br de nível prata ou ouro. A conta bronze não assina.",
            "Compartilhe o PDF e envie a cópia no site assinador.iti.br. Nenhuma senha do Gov.br é pedida neste aplicativo.",
            "Baixe a cópia assinada e confira em validar.iti.gov.br.",
            "Volte aqui e guarde o PDF assinado.",
        )
        else -> listOf(
            "É preciso contratar uma autoridade de carimbo do tempo credenciada na ICP-Brasil.",
            "Compartilhe o PDF e peça o carimbo a ela. O carimbo mostra quando o arquivo chegou lá, não quando as fotos foram feitas.",
            "Volte aqui e guarde o PDF carimbado.",
        )
    }

    fun failure(cause: Throwable): String {
        val message = cause.message.orEmpty()
        return when {
            "not a PDF" in message || "empty file" in message -> "Este arquivo não é um PDF. Escolha a cópia assinada em PDF."
            "incomplete PDF" in message -> "O PDF está incompleto. Baixe a cópia assinada outra vez."
            "too large" in message || "invalid PDF size" in message -> "Este arquivo é grande demais. O limite é 50 MB."
            "must differ" in message -> "Este é o PDF original, sem assinatura. Escolha a cópia que você assinou."
            else -> fileFailureText(cause, "Não deu para guardar o arquivo. O PDF original não mudou. Tente de novo.")
        }
    }
}
