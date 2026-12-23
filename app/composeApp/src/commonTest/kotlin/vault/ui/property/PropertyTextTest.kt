package vault.ui.property

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import vault.local.db.PropertyEligibility

class PropertyTextTest {
    private fun status(vararg cards: vault.local.InspectionCard) = propertyStatus(cards.map { it.inspection }, 0)

    private fun removal(tenancies: Int = 0, occurrences: Int = 0, inspections: Int = 0, linked: Boolean = false) =
        PropertyEligibility("prop", false, tenancies, occurrences, linked, inspections)

    @Test
    fun theListSaysWhatExists() {
        assertEquals(listOf("Nenhuma vistoria ainda"), status())
        assertEquals(listOf("Vistoria de entrada em andamento"), status(entry("a", 1, sealed = false)))
        assertEquals(listOf("Entrada concluída em 12/01/2026"), status(entry("a", 12)))
        assertEquals(listOf("Vistoria técnica concluída em 03/01/2026"), status(technical(3)))
    }

    @Test
    fun theListPutsUnfinishedWorkBeforeTheLatestConclusion() {
        assertEquals(
            listOf("Vistoria de saída em andamento", "Entrada concluída em 12/01/2026"),
            status(technical(2), entry("a", 12), exit("a", 20, sealed = false)),
        )
        assertEquals("2 vistorias em andamento", status(entry("a", 1, false), technical(2, false)).first())
    }

    @Test
    fun anEmptyPropertyCanBeDeleted() {
        assertNull(deletionBlock(removal(), inspections = 0))
    }

    @Test
    fun aBlockedDeletionSaysWhatToDo() {
        assertEquals(PropertyStrings.deleteFirst(2, 0), deletionBlock(removal(tenancies = 1, inspections = 2), 2))
        assertEquals(PropertyStrings.deleteFirst(0, 1), deletionBlock(removal(tenancies = 1, occurrences = 1), 0))
        assertEquals(
            "Para excluir o imóvel, exclua antes o que foi registrado nele: 1 vistoria e 2 problemas.",
            deletionBlock(removal(tenancies = 1, occurrences = 2), 1),
        )
        assertEquals(PropertyStrings.keptByRental, deletionBlock(removal(tenancies = 1), 0))
        assertEquals(PropertyStrings.keptByAccount, deletionBlock(removal(linked = true), 0))
    }

    // Deleting what was recorded would not free this Property.
    @Test
    fun anAccountIsSaidBeforeInspections() {
        assertEquals(PropertyStrings.keptByAccount, deletionBlock(removal(tenancies = 1, linked = true), 3))
    }
}
