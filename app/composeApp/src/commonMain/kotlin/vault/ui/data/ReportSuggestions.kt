package vault.ui.data

import vault.ui.Strings

// Texts inserted only when the user taps them, always editable afterwards.
// They describe what the app knows; analysis and conclusions have none.
internal object ReportSuggestions {
    val purposes = listOf("Recebimento de imóvel", "Entrega de obra", "Vistoria cautelar", "Estado de conservação")
    val titles = listOf("Arquiteto(a) e urbanista", "Engenheiro(a) civil")
    val roles = listOf("Inquilino(a)", "Proprietário(a)", "Imobiliária", "Vistoriador(a)")

    const val methods =
        "Vistoria visual dos ambientes acessíveis, com registro fotográfico por ambiente. " +
            "Não foram realizados ensaios, medições ou abertura de elementos construtivos."
    const val limitations =
        "O registro mostra apenas o que estava visível e acessível no dia da vistoria. " +
            "Instalações embutidas, partes ocultas e ambientes sem acesso não foram verificados."

    fun scope(facts: ReportFacts): String? =
        if (facts.rooms.isEmpty()) null else "Vistoria visual dos ambientes: ${Strings.joined(facts.rooms)}."

    fun summary(facts: ReportFacts): String? {
        if (facts.photos == 0) return null
        val rooms = Strings.plural(facts.rooms.size, "ambiente", "ambientes")
        val photos = Strings.photos(facts.photos)
        return if (facts.problems == 0) {
            "Vistoria com $rooms e $photos, sem observações registradas."
        } else {
            "Vistoria com $rooms, $photos e ${Strings.plural(facts.problems, "observação registrada", "observações registradas")}."
        }
    }
}
