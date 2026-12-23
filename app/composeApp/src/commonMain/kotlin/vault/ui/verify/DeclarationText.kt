package vault.ui.verify

import vault.local.CERT_TIME_ABSENT
import vault.local.DeclarationCheck
import vault.local.DeclarationIntent
import vault.local.formatDeviceDate
import vault.local.formatDeviceTime

// Words for the declarations people attach to a finished Report.
object DeclarationText {
    fun title(intent: DeclarationIntent): String = when (intent) {
        DeclarationIntent.AUTHOR -> "Declaração de autoria"
        DeclarationIntent.RECEIVED -> "Declaração de recebimento"
        DeclarationIntent.AGREED -> "Declaração de concordância"
        DeclarationIntent.DISAGREED -> "Declaração de discordância"
    }

    const val noName = "Sem nome informado"
    const val holder = "Titular do certificado"
    const val signature = "Assinatura"
    const val recorded = "Registrada em"
    const val validity = "Validade do certificado"
    const val chain = "Sequência de certificados"
    const val known = "Emissor conhecido por você"
    const val revocation = "Cancelamento do certificado"
    const val time = "Hora oficial (carimbo do tempo)"
    const val subject = "Dados do certificado"
    const val issuer = "Emissor do certificado"
    const val code = "Código de quem assinou"

    const val signedByDevice = "Sem certificado pessoal. Assinada pela chave do aparelho."
    const val thisPhone = "É este celular"
    const val yes = "Sim, você comparou o código"
    const val no = "Não"
    const val notChecked = "Não conferido. Precisa de internet."
    const val noTime = "Não há"
    const val externalTime = "Há um carimbo guardado, não conferido aqui"
    const val showDetails = "Ver detalhes técnicos"
    const val hideDetails = "Ocultar detalhes técnicos"

    fun deviceClock(time: String) = "$time, pelo relógio do aparelho"

    fun period(from: String, until: String, state: String) = "De $from a $until. $state"
    const val expired = "Vencido hoje, pelo relógio deste celular."
    const val notYetValid = "Ainda não começou a valer, pelo relógio deste celular."
    const val current = "Dentro do prazo, pelo relógio deste celular."
}

// Whether the user can tell whose key signed a declaration.
enum class SignerKnown { THIS_PHONE, COMPARED, UNKNOWN }

// Holder, signature, validity, trust and time are separate answers; one of
// them never stands for another.
internal fun declarationLines(item: DeclarationCheck, known: SignerKnown, offsetMinutes: Int): List<DetailLine> = buildList {
    val certificate = item.certificate
    add(DetailLine(DeclarationText.holder, certificate?.let { certificateHolder(it.subject) } ?: DeclarationText.signedByDevice))
    add(DetailLine(DeclarationText.signature, if (item.valid) VerifyStrings.matches else VerifyStrings.doesNotMatch))
    val status = item.certificateStatus
    if (certificate != null && status != null) {
        val state = when {
            status.expiredAtDevice -> DeclarationText.expired
            status.notYetValidAtDevice -> DeclarationText.notYetValid
            else -> DeclarationText.current
        }
        val from = formatDeviceDate(certificate.validFrom, offsetMinutes) ?: certificate.validFrom
        val until = formatDeviceDate(certificate.validUntil, offsetMinutes) ?: certificate.validUntil
        add(DetailLine(DeclarationText.validity, DeclarationText.period(from, until, state)))
        add(DetailLine(DeclarationText.chain, if (status.chainValid) VerifyStrings.matches else VerifyStrings.doesNotMatch))
        add(DetailLine(DeclarationText.revocation, DeclarationText.notChecked))
    }
    val knownText = when (known) {
        SignerKnown.THIS_PHONE -> DeclarationText.thisPhone
        SignerKnown.COMPARED -> DeclarationText.yes
        SignerKnown.UNKNOWN -> DeclarationText.no
    }
    add(DetailLine(DeclarationText.known, knownText))
    val recorded = formatDeviceTime(item.createdAtDevice, offsetMinutes) ?: item.createdAtDevice
    add(DetailLine(DeclarationText.recorded, DeclarationText.deviceClock(recorded)))
    val trustedTime = status?.trustedTime ?: CERT_TIME_ABSENT
    add(DetailLine(DeclarationText.time, if (trustedTime == CERT_TIME_ABSENT) DeclarationText.noTime else DeclarationText.externalTime))
}

private val commonName = Regex("""(?:^|,)\s*CN=((?:\\.|[^,\\])+)""", RegexOption.IGNORE_CASE)

// The person or company inside "CN=Ana Silva,OU=...,C=BR".
internal fun certificateHolder(subject: String): String =
    commonName.find(subject)?.groupValues?.get(1)?.replace(Regex("""\\(.)"""), "$1")?.trim() ?: subject
