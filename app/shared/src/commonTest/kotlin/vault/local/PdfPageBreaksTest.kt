package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val headings = setOf(TextKind.TITLE, TextKind.HEADING, TextKind.LABEL)

// Content of many lengths moves every heading through the foot of a page.
class PdfPageBreaksTest {
    private fun details(size: Int, technical: Boolean): ReportDetails {
        val text = List(size) { "Linha $it do texto declarado." }.joinToString("\n")
        val line = "Linha declarada."
        val base = ReportDetails(authorName = "Autora", authorTitle = "Arquiteta", participants = "Locatário", purpose = text, scope = line,
            limitations = text, analysis = text, conclusions = line, recommendations = text, standards = line,
            context = ReportContext(summary = text, keywords = line, references = line, documentsReviewed = line, contractReference = text))
        return if (!technical) base else base.copy(profile = "technical", council = "CAU", councilState = "MT", registration = "A1",
            responsibilityType = "RRT", responsibilityReference = "1", responsibilityDocument = ResponsibilityDocument("id", "rrt.pdf", 10, "b".repeat(64)))
    }

    @Test
    fun noHeadingOrLabelEndsAPage() {
        val rooms = List(5) { PlanRoom("Ambiente $it", listOf(ShotCategory.OVERVIEW, null)) } + PlanRoom("Vazio", emptyList())
        for (size in 0..60) for (metrics in listOf(TallPdfMetrics, object : PdfTextMetrics {})) {
            val model = planModel(rooms, List(size % 14) { PlanFinding(it % 10 + 1, note = "Nota. ".repeat(size * 4)) },
                details(size, technical = size % 2 == 0), kind = if (size % 2 == 0) KIND_TECHNICAL else KIND_ENTRY)
            val pages = paginateModel(model, metrics, if (size % 3 == 0) portraitPhoto else landscapePhoto)
            assertEquals((1..pages.size).toList(), pages.map { it.number })
            for (page in pages.drop(1)) {
                val foot = page.texts().maxOf { it.rect!!.y }
                val last = page.texts().filter { it.rect!!.y == foot }
                assertTrue(last.any { it.kind !in headings }, "size $size page ${page.number}: ${last.map { it.text }}")
                page.texts().forEach { assertTrue(it.rect!!.y + it.rect.h <= bottomLimitPt() + 0.001, it.text) }
                assertTrue(page.texts().any { it.kind !in headings && it.rect!!.y > 99.0 })
            }
        }
    }

    @Test
    fun roomTableNeverLeavesItsHeaderAlone() {
        val rooms = List(30) { PlanRoom("Ambiente $it", listOf(ShotCategory.OVERVIEW)) }
        for (size in 0..45) {
            val pages = paginateModel(planModel(rooms, details = details(size, technical = false)), TallPdfMetrics, landscapePhoto)
            val tables = pages.filter { page -> page.texts().any { it.text == "PÁG." } }
            for (page in tables) {
                val header = page.texts().single { it.text == "PÁG." }.rect!!
                assertTrue(page.texts().any { it.kind == TextKind.BODY && it.rect!!.x == header.x && it.rect.y > header.y }, "size $size")
            }
            assertEquals(30, tables.sumOf { page -> page.texts().count { it.text.startsWith("Ambiente ") } })
        }
    }

    @Test
    fun categoryCardsKeepTheirWholeNoteOnTheSamePage() {
        for (count in 1..4) for (size in 0..45) {
            val rooms = List(count) { PlanRoom("Ambiente $it", listOf(ShotCategory.OVERVIEW)) }
            val pages = paginateModel(planModel(rooms, details = details(size, technical = false)), TallPdfMetrics, landscapePhoto)
            val cards = pages.single { page -> page.texts().any { it.text == "Fotos sugeridas por categoria" } }
            assertTrue(cards.texts().any { it.text.endsWith("ausência de problemas.") }, "$count rooms, size $size")
        }
    }

    @Test
    fun longUnbrokenWordsWrapInsideTheirColumns() {
        val word = "Ж".repeat(400)
        val model = planModel(listOf(PlanRoom("W".repeat(MAX_ROOM_LABEL), listOf(ShotCategory.OVERVIEW))), listOf(PlanFinding(1, note = word)),
            ReportDetails(authorName = word, participants = word, purpose = word), address = word)
        val pages = paginateModel(model, TallPdfMetrics, landscapePhoto)
        for (text in pages.flatMap { it.texts() }) {
            assertTrue(text.text.length * text.kind.size * 0.55 <= text.rect!!.w + 0.001 || text.align != PdfAlign.LEFT, text.text)
            assertTrue(text.rect!!.x + text.rect.w <= pdfRight + 0.001, text.text)
        }
        // Address, author, participants, purpose and note keep every character.
        assertEquals(5 * 400, pages.drop(1).flatMap { it.texts() }.sumOf { line -> line.text.count { it == 'Ж' } })
    }

    @Test
    fun layoutIdentityIsPrintedOnceInTheTechnicalSection() {
        val pages = paginateModel(planModel(listOf(PlanRoom("Sala", listOf(ShotCategory.OVERVIEW)))), landscapePhoto)
        assertEquals(1, pages.lines().count { "Layout local-pdf/v6 · fotos em tamanho padrão" in it })
        assertTrue(pages.last().items.any { it is PageItem.HashRow })
        assertTrue("Imagem codificada 4000×3000 px" in pages.last().texts().joinToString("\n") { it.text })
    }
}
