package vault.ui.review

import vault.local.CompareSummary
import vault.local.CompareTag
import vault.local.PositionPair
import vault.local.ShotCategory
import vault.ui.photos.photo
import kotlin.test.Test
import kotlin.test.assertEquals

class ReviewChangesTest {
    private fun pair(shot: ShotCategory, tag: CompareTag? = null, entry: Boolean = true, exit: Boolean = true) = PositionPair(
        entryRoomId = "entry", exitRoomId = "exit", roomLabel = "Sala", category = shot,
        entryEvidence = if (entry) photo("e") else null, exitEvidence = if (exit) photo("s") else null, tag = tag,
    )

    @Test
    fun aPositionWithoutBothPhotosIsNeverLeftToCompare() {
        val done = changesSoFar(
            listOf(
                pair(ShotCategory.OVERVIEW, CompareTag.NO_CHANGE), pair(ShotCategory.WALLS, CompareTag.CHANGED),
                pair(ShotCategory.FLOOR, exit = false), pair(ShotCategory.CEILING, entry = false),
                pair(ShotCategory.OPENINGS, entry = false, exit = false),
            ),
        )
        assertEquals(CompareSummary(pairs = 2, tagged = 2, changed = 1, wear = 0), done)
        assertEquals("1 com mudança.", ReviewStrings.changes(done))
    }

    @Test
    fun whatIsLeftToCompareIsCounted() {
        val some = changesSoFar(listOf(pair(ShotCategory.OVERVIEW, CompareTag.WEAR), pair(ShotCategory.WALLS), pair(ShotCategory.FLOOR)))
        assertEquals("1 com desgaste de uso. Falta comparar 2 itens.", ReviewStrings.changes(some))
    }

    @Test
    fun withoutAnyPairTheReasonIsSaid() {
        val none = changesSoFar(listOf(pair(ShotCategory.OVERVIEW, exit = false)))
        assertEquals("Ainda não há fotos do mesmo ponto na entrada e na saída.", ReviewStrings.changes(none))
    }
}
