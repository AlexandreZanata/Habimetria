package vault.local

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PdfCoverTest {
    private val sala = PlanRoom("Sala", listOf(ShotCategory.OVERVIEW))

    private fun cover(model: PdfModel, metrics: PdfTextMetrics = TallPdfMetrics) = paginateModel(model, metrics, landscapePhoto).first().texts()
    private fun List<PageItem.Text>.joined() = joinToString(" ") { it.text }

    @Test
    fun coverSaysWhatWhereWhenByWhomAndForWhom() {
        val details = ReportDetails(authorName = "Paula Souza", authorTitle = "Arquiteta", participants = "Locatário: João Lima",
            propertyMunicipality = "Sorriso", propertyState = "MT",
            context = ReportContext(inspectionDate = "2026-12-22", organization = "Escritório Exemplo"))
        val text = cover(planModel(listOf(sala), details = details, kind = KIND_EXIT))
        val joined = text.joined()
        for (expected in listOf("Vistoria de saída", PLAN_ADDRESS, "Sorriso / MT", "DATA DA VISTORIA 22/12/2026",
            "RESPONSÁVEL DECLARADO Paula Souza Arquiteta Escritório Exemplo", "PARTICIPANTES Locatário: João Lima")) {
            assertTrue(expected in joined, "$expected\n$joined")
        }
        assertTrue("informadas pelo dispositivo" in joined)
    }

    @Test
    fun nothingIsInventedWhenNobodyAndNoDateWereInformed() {
        val joined = cover(planModel(listOf(sala))).joined()
        assertTrue("LACRE NO DISPOSITIVO ${formatSealedAtDevice(PLAN_CAPTURED_AT)}" in joined, joined)
        for (absent in listOf("DATA DA VISTORIA", "RESPONSÁVEL", "PARTICIPANTES", "Não informad", "null")) assertFalse(absent in joined, absent)
    }

    // An exit copies the organization of its entry, never the person.
    @Test
    fun anOrganizationWithoutAPersonIsNotTheDeclaredResponsible() {
        val details = ReportDetails(context = ReportContext(organization = "Escritório Exemplo"))
        val pages = paginateModel(planModel(listOf(sala), details = details, kind = KIND_EXIT), TallPdfMetrics, landscapePhoto)
        val cover = pages[0].texts().joined()
        assertTrue("ORGANIZAÇÃO Escritório Exemplo" in cover, cover)
        assertFalse("RESPONSÁVEL" in cover, cover)
        assertTrue("O nome do responsável não foi informado." in pages[1].texts().joined())
    }

    @Test
    fun thePointerToTheFullTextHoldsWhenTheIdentificationTakesSeveralPages() {
        val details = ReportDetails(participants = "Participante declarado. ".repeat(20),
            context = ReportContext(contractReference = "Cláusula do contrato. ".repeat(120)))
        val pages = paginateModel(planModel(listOf(sala), details = details), TallPdfMetrics, landscapePhoto)
        assertTrue("PARTICIPANTES Texto completo na seção 01" in pages[0].texts().joined())
        assertFalse("Participante declarado." in pages[1].texts().joined())
        val printed = pages.filter { "Participante declarado." in it.texts().joined() }
        assertTrue(printed.isNotEmpty() && printed.all { it.texts().first().text.startsWith("01 / IDENTIFICAÇÃO") })
    }

    @Test
    fun totalsAgreeInNumber() {
        val one = cover(planModel(listOf(sala), listOf(PlanFinding(1)))).map { it.text }
        assertTrue(one.containsAll(listOf("ambiente", "foto", "observação")), "$one")
        val many = cover(planModel(listOf(sala, sala), listOf(PlanFinding(1), PlanFinding(2)))).map { it.text }
        assertTrue(many.containsAll(listOf("ambientes", "fotos", "observações")), "$many")
    }

    @Test
    fun longAddressAndNamesShrinkOrPointToThePageThatPrintsThemInFull() {
        val city = ReportDetails(propertyMunicipality = "São José do Vale do Rio Preto", propertyState = "RJ",
            authorName = "Maria Aparecida dos Santos Oliveira", authorTitle = "Engenheira civil e perita em edificações " + "x".repeat(200),
            participants = "Locatário e locador. ".repeat(20))
        val address = "Avenida Presidente Juscelino Kubitschek de Oliveira, 12345, Bloco Jacarandá, Apto 1203 — Jardim Novo Horizonte"
        val text = cover(planModel(listOf(sala), details = city, address = address))
        assertTrue(address in text.joined() && "São José do Vale do Rio Preto / RJ" in text.joined(), text.joined())
        assertTrue("RESPONSÁVEL DECLARADO Maria Aparecida dos Santos Oliveira PARTICIPANTES Texto completo na seção 01" in text.joined(), text.joined())
        val huge = "Rua " + "Comprida".repeat(80)
        val pages = paginateModel(planModel(listOf(sala), address = huge), TallPdfMetrics, landscapePhoto)
        assertTrue("Endereço completo na seção 01" in pages[0].texts().joined())
        assertTrue(huge in pages[1].texts().joinToString("") { it.text }.replace("Rua", "Rua "))
    }

    @Test
    fun coverTextNeverOverlapsInAnyColumn() {
        val details = ReportDetails(authorName = "Maria Aparecida dos Santos", authorTitle = "Arquiteta e urbanista", participants = "Locatário: João Lima\nLocador: Ana",
            propertyMunicipality = "Sorriso", propertyState = "MT", context = ReportContext(inspectionDate = "2026-12-22"))
        val texts = cover(planModel(listOf(sala), details = details, address = "Rua das Palmeiras Imperiais, 1234, Apto 101, Bloco B — Jardim das Flores"))
        for ((index, a) in texts.withIndex()) for (b in texts.drop(index + 1)) {
            val first = a.rect!!
            val second = b.rect!!
            val apart = first.x + first.w <= second.x + 0.01 || second.x + second.w <= first.x + 0.01 ||
                first.y + first.h <= second.y + 0.01 || second.y + second.h <= first.y + 0.01
            // The huge title lines are set tighter than their line box.
            assertTrue(apart || a.kind == TextKind.COVER_TITLE, "${a.text} / ${b.text}")
        }
        assertTrue(texts.all { it.rect!!.y + it.rect.h <= 789.0 })
    }
}
