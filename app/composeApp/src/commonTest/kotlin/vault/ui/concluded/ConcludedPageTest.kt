package vault.ui.concluded

import vault.local.EXTERNAL_METHOD_GOVBR
import vault.local.EXTERNAL_METHOD_PADES
import vault.local.EXTERNAL_METHOD_TIMESTAMP
import vault.local.FindingRow
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.KIND_TECHNICAL
import vault.local.ShotCategory
import vault.local.db.LocalRoom
import vault.ui.photos.photo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConcludedPageTest {
    private val pdf = "Vistoria de entrada - Rua das Flores 120 - 2026-12-22.pdf"

    @Test
    fun nextStepsMatchTheKindOfInspection() {
        assertEquals(listOf(NextStep.START_EXIT, NextStep.NEW_PROBLEM), nextSteps(card(KIND_ENTRY), hasEntry = false))
        assertEquals(listOf(NextStep.NEW_PROBLEM), nextSteps(card(KIND_ENTRY, linkedExit = true), hasEntry = false))
        assertEquals(listOf(NextStep.NEW_PROBLEM), nextSteps(card(KIND_ENTRY, archived = true), hasEntry = false))
        assertEquals(listOf(NextStep.COMPARE, NextStep.NEW_PROBLEM), nextSteps(card(KIND_EXIT), hasEntry = true))
        assertEquals(listOf(NextStep.NEW_PROBLEM), nextSteps(card(KIND_EXIT), hasEntry = false))
        assertEquals(emptyList(), nextSteps(card(KIND_TECHNICAL, tenancyId = null, propertyId = null), hasEntry = false))
    }

    @Test
    fun sharedFilesHaveReadableNames() {
        assertEquals("ART - $pdf", responsibilityFileName("ART", pdf))
        assertEquals("RRT - $pdf", responsibilityFileName("RRT", pdf))
        assertEquals("ART-RRT - $pdf", responsibilityFileName("", pdf))
        val base = pdf.removeSuffix(".pdf")
        assertEquals("$base - assinado.pdf", signedFileName(EXTERNAL_METHOD_PADES, pdf))
        assertEquals("$base - assinado.pdf", signedFileName(EXTERNAL_METHOD_GOVBR, pdf))
        assertEquals("$base - carimbo.pdf", signedFileName(EXTERNAL_METHOD_TIMESTAMP, pdf))
    }

    @Test
    fun technicalDetailsShowWhatExists() {
        val stored = StoredReports(listOf(report("rep_1", 2)), "dada", 5, "0011223344556677", keyInHardware = true, hasSignedCopy = false)
        val lines = reportDetailLines(stored, stored.latest, offsetMinutes = -180).associate { it.label to it.value }
        assertEquals("2", lines[AdvancedStrings.detailVersion])
        assertEquals("22/12/2026 às 15:30", lines[AdvancedStrings.detailGenerated])
        assertEquals("bb", lines[AdvancedStrings.detailPdf])
        assertTrue("0011 2233 4455 6677" in lines.values)
        val withoutPdf = StoredReports(emptyList(), "dada", 5, "0011", keyInHardware = false, hasSignedCopy = false)
        assertEquals(4, reportDetailLines(withoutPdf, withoutPdf.latest, 0).size)
    }

    @Test
    fun photosAreGroupedByRoomInTheOrderTheyWereAskedFor() {
        val rooms = listOf(LocalRoom("sala", "insp", "k1", "Sala", 0, ""), LocalRoom("quarto", "insp", "k2", "Quarto", 1, ""))
        val photos = listOf(
            photo("extra", null, 1), photo("piso", ShotCategory.FLOOR, 2), photo("geral", ShotCategory.OVERVIEW, 3),
            photo("solta", null, 4).copy(roomId = null),
        )
        val problem = FindingRow("f1", "sala", "Sala", "piso", 2, "scratch", "Risco", null)
        val result = concludedRooms(rooms, photos, listOf(problem))
        assertEquals(listOf("Sala", "Quarto", "Sem cômodo"), result.map { it.label })
        assertEquals(listOf("geral", "piso", "extra"), result.first().photos.map { it.id })
        assertEquals(listOf(problem), result.first().problemsOf("piso"))
        assertEquals(emptyList(), result[1].photos)
        assertEquals(listOf("solta"), result.last().photos.map { it.id })
    }
}
