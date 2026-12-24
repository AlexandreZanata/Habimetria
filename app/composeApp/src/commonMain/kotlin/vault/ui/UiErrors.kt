package vault.ui

import vault.local.LocalValidationException
import vault.local.SealedModificationException

// The one place where failures become words. Technical text and raw IDs
// never reach the user; what is safe is said by the screen that knows.
fun userErrorMessage(e: Throwable): String {
    if (e is SealedModificationException) return Strings.concludedLocked
    val raw = (e as? LocalValidationException)?.message ?: return Strings.actionFailed
    return messages.firstOrNull { (key, _) -> key in raw }?.second ?: Strings.actionFailed
}

private val messages = listOf(
    "is SEALED" to Strings.concludedLocked,
    "address too short" to "Escreva o endereço completo.",
    "street too short" to "Escreva o nome da rua.",
    "number required" to "Informe o número do imóvel. Sem número? Escreva S/N.",
    "neighborhood too short" to "Escreva o nome do bairro.",
    "room label required" to "Dê um nome ao cômodo.",
    "label over" to "Esse nome é muito longo. Use um mais curto.",
    "room has" to "Apague as fotos deste cômodo antes de removê-lo.",
    "evidence not found" to "Essa foto não existe mais.",
    "sealed entry required" to "Finalize a vistoria de entrada antes de fazer a saída.",
    "entry must be sealed" to "Finalize a vistoria de entrada antes de fazer a saída.",
    "exit already" to "A vistoria de saída deste aluguel já existe.",
    "archived" to "Este imóvel está arquivado. Restaure-o para começar uma vistoria.",
    "file too large" to "Esse arquivo é grande demais.",
    "not found" to Strings.recordMissing,
)
