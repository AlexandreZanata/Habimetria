package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PdfRoomPagesTest {
    private val overview = ShotCategory.OVERVIEW

    @Test
    fun photoCaptionObservationsAndClaimsComeInThisOrder() {
        val model = planModel(listOf(PlanRoom("Sala", listOf(overview))), listOf(PlanFinding(1, note = "NOTA A"), PlanFinding(1, "STAIN", "NOTA B")))
        val page = paginateModel(model, TallPdfMetrics, landscapePhoto).roomPages().single()
        val photo = page.items.filterIsInstance<PageItem.Photo>().single().rect
        fun top(text: String) = page.texts().single { text in it.text }.rect!!.y
        val order = listOf(photo.y, top("E01 · Sala · Visão geral"), top("OBS-01 / TRINCA / E01"), top("NOTA A"),
            top("OBS-02 / MANCHA / E01"), top("NOTA B"), top("DADOS DA FOTO E01"), top("Captura:"), top("FOTOS SUGERIDAS PARA O AMBIENTE"))
        assertEquals(order.sorted(), order)
        assertTrue(top("E01 · Sala · Visão geral") >= photo.y + photo.h)
        assertEquals(TextKind.SMALL, page.texts().single { "Captura:" in it.text }.kind)
    }

    @Test
    fun photoWithoutCategoryIsNamedByWhatItShows() {
        val model = planModel(listOf(PlanRoom("Sala", listOf(null, null, ShotCategory.OPENINGS))), listOf(PlanFinding(1)))
        val pages = paginateModel(model, landscapePhoto).roomPages()
        val closeUp = listOf(pages[0]).printed()
        assertTrue("E01 / DETALHE DO PROBLEMA" in closeUp && "Categoria da foto: Detalhe do problema" in closeUp, closeUp)
        assertTrue("E01 · Sala · Detalhe do problema" in closeUp)
        val free = listOf(pages[1]).printed()
        assertTrue("E02 / FOTO DO AMBIENTE" in free && "Categoria da foto: Foto do ambiente" in free, free)
        assertTrue("E03 / PORTAS E JANELAS" in listOf(pages[2]).printed())
        val everything = paginateModel(model, landscapePhoto).printed()
        for (old in listOf("registrada\n", "REGISTRADA", "Portas / janelas", "Aberturas")) assertFalse(old in everything, old)
    }

    @Test
    fun aPhotoWithoutObservationGetsABadgeAndNoPanel() {
        val pages = paginateModel(planModel(listOf(PlanRoom("Sala", listOf(overview, ShotCategory.FLOOR)))), landscapePhoto)
        for (page in pages.roomPages()) {
            assertTrue(page.texts().any { it.text == "SEM OBSERVAÇÃO" })
            assertEquals(1, page.items.count { it is PageItem.Fill }) // the badge itself
        }
        assertEquals(listOf("FOTO 01 DE 02", "FOTO 02 DE 02"), pages.lines().filter { it.startsWith("FOTO 0") })
        assertEquals(1, pages.lines().count { it.startsWith("FOTOS SUGERIDAS PARA") })
    }

    @Test
    fun suggestedShotsAreListedInWords() {
        val room = PlanRoom("Sala", listOf(overview, ShotCategory.WALLS), notApplicable = "CEILING,FLOOR")
        assertTrue("Falta foto de: Portas e janelas\nNão tem neste ambiente: " in paginateModel(planModel(listOf(room)), landscapePhoto).printed())
        val complete = paginateModel(planModel(listOf(PlanRoom("Sala", ShotCategory.all()))), landscapePhoto).printed()
        assertTrue("Todas as fotos sugeridas foram feitas." in complete)
        val nothingApplies = PlanRoom("Vão", listOf(null), ShotCategory.all().joinToString(",") { it.name })
        assertFalse("Todas as fotos" in paginateModel(planModel(listOf(nothingApplies)), landscapePhoto).printed())
        for (never in listOf("obertura", "%", "evidência", "Evidência")) assertFalse(never in complete, never)
    }

    @Test
    fun photoStaysWithItsHeadingAndCaptionInEveryLayout() {
        val label = "Dependência completa de empregada com lavanderia integrada e corredor lateral xx"
        assertEquals(MAX_ROOM_LABEL, label.length)
        for (layout in PHOTO_LAYOUTS) for (dims in listOf<(String) -> ImageDims?>(landscapePhoto, portraitPhoto, { ImageDims(500, 5000) }, { ImageDims(8000, 400) })) {
            val room = PlanRoom(label, listOf(overview, null))
            val model = planModel(listOf(room), List(3) { PlanFinding(2, note = "Nota longa. ".repeat(60)) }, ReportDetails(photoLayout = layout))
            val pages = paginateModel(model, TallPdfMetrics, dims).roomPages()
            assertEquals(2, pages.size)
            for (page in pages) {
                val photo = page.items.filterIsInstance<PageItem.Photo>().single()
                assertTrue(page.texts().any { it.kind == TextKind.TITLE })
                val caption = page.texts().first { it.kind == TextKind.CAPTION && it.rect!!.y >= photo.rect.y + photo.rect.h }
                assertTrue(caption.text.startsWith(evidenceReference(photo.entry.sequence)), caption.text)
                val size = dims("")!!
                assertEquals(size.width.toDouble() / size.height, photo.rect.w / photo.rect.h, 1e-6)
                assertTrue(photo.rect.h > 20)
            }
        }
    }

    @Test
    fun enlargedPhotoSharesThePageWithItsTextWhenItStaysLargerThanStandard() {
        val rooms = listOf(PlanRoom("Sala", listOf(overview)))
        val enlarged = ReportDetails(photoLayout = "detail")
        fun heights(findings: List<PlanFinding>) = paginateModel(planModel(rooms, findings, enlarged), TallPdfMetrics, portraitPhoto)
            .let { pages -> pages.count { page -> page.lines { "REGISTRO POR AMBIENTE" in it } } to pages.roomPages().single().items.filterIsInstance<PageItem.Photo>().single().rect.h }
        val (pages, height) = heights(listOf(PlanFinding(1, note = "Curta")))
        assertEquals(1, pages)
        assertTrue(height > PDF_MAX_PHOTO_HEIGHT_PT, "$height")
        // Text that needs another page anyway does not cost the photo its size.
        val (longPages, longHeight) = heights(List(4) { PlanFinding(1, note = "Longa. ".repeat(100)) })
        assertTrue(longPages > 1)
        assertEquals(520.0, longHeight, 0.001)
    }

    private fun RenderPage.lines(match: (String) -> Boolean) = texts().any { match(it.text) }
}
