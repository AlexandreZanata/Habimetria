package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ABSENCE = "A ausência de observação não equivale à aprovação do ambiente."
private val sectionLabel = Regex("""^(\d{2}) / """)
private val roomLabel = Regex("""^03\.(\d{2}) / """)

class PdfSummaryTest {
    private val overview = listOf(ShotCategory.OVERVIEW)
    private val declared = ReportDetails(conclusions = "CONCLUSÃO", context = ReportContext(summary = "TEXTO DO RESUMO", keywords = "PALAVRAS"))

    private fun summaryPage(pages: List<RenderPage>) = pages.single { page -> page.texts().any { it.text == "Síntese e navegação" } }

    @Test
    fun summaryOpensItsSectionAndTheAbsenceNoteIsSaidOnce() {
        val rooms = List(5) { PlanRoom("Ambiente $it", overview) }
        for (findings in listOf(emptyList(), listOf(PlanFinding(2)))) {
            val pages = paginateModel(planModel(rooms, findings, declared), TallPdfMetrics, landscapePhoto)
            assertEquals(2, pages.lines().joinToString(" ").split(ABSENCE).size)
            val page = summaryPage(pages)
            assertTrue(ABSENCE in page.texts().joinToString(" ") { it.text })
            fun top(text: String) = page.texts().single { it.text == text }.rect!!.y
            val order = listOf(top("Síntese e navegação"), top("RESUMO"), top("TEXTO DO RESUMO"), top("PALAVRAS-CHAVE"),
                top("AMBIENTE"), top("Observações registradas"), top("Fotos sugeridas por categoria"))
            assertEquals(order.sorted(), order)
            assertEquals(1, pages.lines().count { it == "TEXTO DO RESUMO" })
        }
    }

    @Test
    fun sectionNumbersAreContinuousWithAndWithoutConclusions() {
        val rooms = listOf(PlanRoom("Sala", overview), PlanRoom("Vazio", emptyList()), PlanRoom("Cozinha", overview))
        fun sections(details: ReportDetails) = paginateModel(planModel(rooms, details = details), landscapePhoto).lines()
            .mapNotNull { sectionLabel.find(it)?.groupValues?.get(1) ?: roomLabel.find(it)?.let { "03" } }.distinct()
        assertEquals(listOf("01", "02", "03", "04"), sections(ReportDetails()))
        assertEquals(listOf("01", "02", "03", "04", "05"), sections(declared))
        val pages = paginateModel(planModel(rooms), landscapePhoto)
        assertEquals(listOf("01", "02"), pages.lines().mapNotNull { roomLabel.find(it)?.groupValues?.get(1) })
        assertTrue(pages.lines().any { it == "04 / DETALHES TÉCNICOS" })
    }

    @Test
    fun emptyRoomIsListedOnceAndTakesNoPage() {
        val rooms = listOf(PlanRoom("Sala", overview), PlanRoom("Varanda", emptyList(), "CEILING"), PlanRoom("Depósito", emptyList()))
        val pages = paginateModel(planModel(rooms), landscapePhoto)
        assertEquals(1, pages.lines().count { "Varanda" in it })
        assertEquals(1, pages.lines().count { "Depósito" in it })
        assertTrue("AMBIENTES SEM FOTO\nVaranda (não tem: Teto); Depósito" in pages.printed(), pages.printed())
        assertEquals(1, pages.roomPages().size)
        assertTrue("3 ambientes · 1 foto · 0 observações" in pages.lines())
        assertFalse(paginateModel(planModel(rooms.take(1)), landscapePhoto).lines().any { "SEM FOTO" in it })
    }

    @Test
    fun totalsAgreeInNumber() {
        val one = paginateModel(planModel(listOf(PlanRoom("Sala", overview)), listOf(PlanFinding(1))), landscapePhoto)
        assertTrue("1 ambiente · 1 foto · 1 observação" in one.lines())
        assertTrue("01 OBSERVAÇÃO" in one.lines())
    }

    @Test
    fun moreThanNineObservationsKeepTheSameNumberInSummaryAndBody() {
        val rooms = List(4) { PlanRoom("Ambiente $it", listOf(ShotCategory.OVERVIEW, null)) }
        val presets = listOf("CRACK", "STAIN", "HOLE", "MOISTURE")
        // Recorded in the opposite order of the photos.
        val findings = List(104) { PlanFinding(8 - it % 8, presets[it % 4], "nota $it") }
        val pages = paginateModel(planModel(rooms, findings), TallPdfMetrics, landscapePhoto)
        val rows = pages.filter { page -> page.items.none { it is PageItem.Photo } }.flatMap { page ->
            val texts = page.texts()
            texts.filter { Regex("""OBS-\d+""").matches(it.text) }.map { number ->
                texts.filter { it.rect!!.y == number.rect!!.y }.sortedBy { it.rect!!.x }.map { it.text.uppercase() }
            }
        }
        val panels = pages.lines().filter { Regex("""OBS-\d+ / """).containsMatchIn(it) }.map { it.split(" / ") }.distinct()
        assertEquals((1..104).map { "OBS-${it.pdfNumber()}" }, rows.map { it.first() })
        assertEquals(rows, panels)
    }

    @Test
    fun categoryCardsUseTheSameNamesAsThePhotos() {
        val lines = summaryPage(paginateModel(planModel(listOf(PlanRoom("Sala", ShotCategory.all()))), landscapePhoto)).texts().map { it.text }
        assertTrue(lines.containsAll(ShotCategory.all().map(::shotCategoryLabel)))
        assertTrue("Portas e janelas" in lines && "5 de 5 fotos sugeridas" in lines)
    }
}
