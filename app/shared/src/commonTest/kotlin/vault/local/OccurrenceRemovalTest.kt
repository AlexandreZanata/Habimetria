package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.PropertyDeleteOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OccurrenceRemovalTest {
    private suspend fun FindingsFixture.problem(property: String, title: String): Pair<String, String> {
        val occurrence = session.occurrences.createOccurrence(property, title, null).id
        val photo = newLocalId("att")
        val stored = session.originals.storeOriginal(photo, pdfTestPhoto())
        session.occurrences.attachPhoto(
            occurrence, "$photo.bin", "image/jpeg", stored.size, stored.sha256, attachmentId = photo,
        )
        return occurrence to photo
    }

    @Test
    fun removesOnlyThatProblemWithItsPhotos() = runTest {
        withFindings {
            val home = property()
            val (removed, removedPhoto) = problem(home, "Vazamento")
            val (kept, keptPhoto) = problem(home, "Tomada solta")

            assertTrue(session.occurrenceRemoval.delete(removed))

            val rows = session.occurrenceRows.forProperty(home)
            assertEquals(listOf(kept), rows.map { it.id })
            assertEquals(listOf(keptPhoto), rows.single().attachments.map { it.id })
            assertFalse(FileSystem.SYSTEM.exists(session.originals.originalPath(removedPhoto).toPath()))
            assertTrue(FileSystem.SYSTEM.exists(session.originals.originalPath(keptPhoto).toPath()))
            assertFalse(session.occurrenceRemoval.delete(removed), "a second tap finds nothing")
        }
    }

    @Test
    fun theLastProblemNoLongerKeepsThePropertyFromBeingDeleted() = runTest {
        withFindings {
            val home = property()
            val (problem) = problem(home, "Vazamento")
            assertFalse(session.propertyRemoval.eligibility(home)!!.canDelete)

            session.occurrenceRemoval.delete(problem)

            assertEquals(PropertyDeleteOutcome.Deleted, session.propertyRemoval.deleteEmpty(home))
        }
    }
}
