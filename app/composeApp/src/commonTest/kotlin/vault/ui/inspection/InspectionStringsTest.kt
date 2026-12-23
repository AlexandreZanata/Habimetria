package vault.ui.inspection

import vault.local.InspectionCard
import vault.local.JourneyStep
import vault.local.KIND_ENTRY
import vault.local.KIND_TECHNICAL
import vault.local.STATUS_DRAFT
import vault.local.db.LocalInspection
import kotlin.test.Test
import kotlin.test.assertEquals

class InspectionStringsTest {
    @Test
    fun aDraftSaysWhatIsLeftInWords() {
        assertEquals("Falta escolher os cômodos", InspectionStrings.progress(draft(rooms = 0)))
        assertEquals("Nenhuma foto ainda", InspectionStrings.progress(draft(rooms = 3)))
        assertEquals(
            "1 foto em 3 cômodos. Ainda faltam algumas.",
            InspectionStrings.progress(draft(rooms = 3, photos = 1)),
        )
        assertEquals(
            "Fotos prontas. Falta revisar e finalizar.",
            InspectionStrings.progress(draft(rooms = 3, photos = 15, step = JourneyStep.REVIEW)),
        )
    }

    @Test
    fun theDateShownIsTheOneThatMatters() {
        assertEquals("Entrada · iniciada em 20/12/2026", InspectionStrings.kindAndDate(KIND_ENTRY, null, "20/12/2026"))
        assertEquals(
            "Técnica · concluída em 22/12/2026",
            InspectionStrings.kindAndDate(KIND_TECHNICAL, "22/12/2026", "20/12/2026"),
        )
        assertEquals("Entrada", InspectionStrings.kindAndDate(KIND_ENTRY, null, null))
    }

    @Test
    fun theExitIsExplainedWithOrWithoutTheEntryDate() {
        assertEquals(
            "Vamos usar os mesmos cômodos da entrada, de 12/01/2026. Você verá a foto antiga para repetir o mesmo ângulo.",
            InspectionStrings.exitBody("12/01/2026"),
        )
        assertEquals(
            "Vamos usar os mesmos cômodos da entrada. Você verá a foto antiga para repetir o mesmo ângulo.",
            InspectionStrings.exitBody(null),
        )
    }

    private fun draft(rooms: Int, photos: Int = 0, step: JourneyStep = JourneyStep.PHOTOS) = InspectionCard(
        inspection = LocalInspection("i", "t", KIND_ENTRY, STATUS_DRAFT, "2026-12-20T12:00:00Z", null, "p"),
        propertyId = "p",
        propertyLabel = "Rua das Flores, 120",
        propertyArchived = false,
        propertyPhotoPath = null,
        roomCount = rooms,
        photoCount = photos,
        findingCount = 0,
        coveredShots = photos,
        requiredShots = rooms * 5,
        readyReportId = null,
        step = step,
        hasLinkedExit = false,
    )
}
