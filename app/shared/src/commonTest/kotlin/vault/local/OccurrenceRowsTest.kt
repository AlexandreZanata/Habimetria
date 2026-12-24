package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalOccurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OccurrenceRowsTest {

    private suspend fun FindingsFixture.attach(occurrenceId: String, note: String? = null): String {
        val id = newLocalId("att")
        val stored = session.originals.storeOriginal(id, pdfTestPhoto())
        session.occurrences.attachPhoto(
            occurrenceId, "$id.bin", "image/jpeg", stored.size, stored.sha256, note, attachmentId = id,
        )
        return id
    }

    @Test
    fun timelineIsNewestFirstWithItsOwnPhotos() = runTest {
        withFindings {
            val home = property()
            val dao = session.db.occurrenceDao()
            dao.insert(LocalOccurrence("occ_mid", home, "Porta empenada", null, "2026-02-01T10:00:00Z"))
            dao.insert(LocalOccurrence("occ_new", home, "Vazamento", "sob a pia", "2026-03-01T10:00:00Z"))
            dao.insert(LocalOccurrence("occ_old", home, "Tomada solta", null, "2026-01-01T10:00:00Z"))
            // Same instant: the one recorded last comes first.
            dao.insert(LocalOccurrence("occ_a", home, "Infiltração", null, "2026-02-01T10:00:00Z"))
            val first = attach("occ_new", "de perto")
            val second = attach("occ_new")
            val other = attach("occ_old")
            val elsewhere = session.occurrences.createOccurrence(property(), "Outro imóvel", null)
            attach(elsewhere.id)

            val rows = session.occurrenceRows.forProperty(home)
            assertEquals(listOf("occ_new", "occ_a", "occ_mid", "occ_old"), rows.map { it.id })
            assertEquals("Vazamento" to "sob a pia", rows.first().title to rows.first().body)
            assertEquals(listOf(first, second), rows.first().attachments.map { it.id })
            assertEquals(listOf("de perto", null), rows.first().attachments.map { it.note })
            assertEquals(listOf(emptyList(), emptyList(), listOf(other)), rows.drop(1).map { row -> row.attachments.map { it.id } })
            assertTrue(rows.flatMap { it.attachments }.all { FileSystem.SYSTEM.exists(it.path.toPath()) })
        }
    }

    @Test
    fun inspectionReadsTheTimelineOfItsProperty() = runTest {
        withFindings {
            val home = property()
            val entry = entry(home)
            val room = repo.addRoom(entry.id, "Sala")
            photo(entry.id, room.id)
            seal(entry.id)
            val occurrence = session.occurrences.createOccurrence(home, "Nova mancha", null)

            assertEquals(listOf(occurrence.id), session.occurrenceRows.forInspection(entry.id).map { it.id })
            assertTrue(session.occurrenceRows.forProperty(property()).isEmpty())
            assertFailsWith<LocalValidationException> { session.occurrenceRows.forInspection("ins_missing") }
        }
    }
}
