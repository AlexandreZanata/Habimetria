package vault.local

import kotlinx.coroutines.test.runTest
import vault.findings.FindingPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LocalFindingsTest {

    @Test
    fun editsTypeAndNoteWithoutTouchingThePhoto() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            val finding = repo.addFinding(room.id, photo.id, FindingPreset.STAIN, "perto da janela")

            val updated = repo.updateFinding(finding.id, "CRACK", "  ")
            assertEquals("CRACK", updated.preset)
            assertEquals(null, updated.note)
            assertEquals(listOf(updated), repo.findingsForEvidence(photo.id))
            assertEquals(finding.id, updated.id)

            assertFailsWith<LocalValidationException> { repo.updateFinding(finding.id, "NOPE", null) }
            assertFailsWith<LocalValidationException> { repo.updateFinding("find_missing", "CRACK", null) }
            assertEquals(listOf(updated), repo.findingsForRoom(room.id))
        }
    }

    @Test
    fun hiddenTypeStillAllowsEditingItsNote() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            val custom = session.findingProblems.addCustom("Cupim")
            val finding = repo.addFindingWithCode(room.id, photo.id, custom.code)
            session.findingProblems.setActive(custom.code, false)

            assertEquals("no batente", repo.updateFinding(finding.id, custom.code, "no batente").note)
            val other = repo.addFinding(room.id, photo.id, FindingPreset.HOLE)
            assertFailsWith<LocalValidationException> { repo.updateFinding(other.id, custom.code, null) }
        }
    }

    @Test
    fun deletingAFindingKeepsThePhotoAndRepeatsSafely() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            val removed = repo.addFinding(room.id, photo.id, FindingPreset.STAIN)
            val kept = repo.addFinding(room.id, photo.id, FindingPreset.HOLE)

            repo.deleteFinding(removed.id)
            repo.deleteFinding(removed.id)
            assertEquals(listOf(kept), repo.findingsForRoom(room.id))
            assertEquals(listOf(photo), repo.evidencesForRoom(room.id))
            assertTrue(session.originals.readOriginal(photo.id).isNotEmpty())
        }
    }

    @Test
    fun sealedFindingsRefuseEditAndRemoval() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            val finding = repo.addFinding(room.id, photo.id, FindingPreset.STAIN, "nota")
            val manifest = seal(inspection)

            assertFailsWith<SealedModificationException> { repo.updateFinding(finding.id, "CRACK", "outra") }
            assertFailsWith<SealedModificationException> { repo.updateFinding(finding.id, "STAIN", "outra") }
            assertFailsWith<SealedModificationException> { repo.deleteFinding(finding.id) }
            assertEquals(listOf(finding), repo.findingsForRoom(room.id))
            assertEquals(manifest, assertNotNull(session.db.manifestDao().getByInspection(inspection)))
        }
    }

    @Test
    fun aPhotoThatCannotBeRemovedKeepsItsFindings() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            val finding = repo.addFinding(room.id, photo.id, FindingPreset.STAIN)
            session.whileFailing("DELETE ON evidences") { assertFails { repo.deleteEvidence(photo.id) } }
            assertEquals(listOf(finding), repo.findingsForEvidence(photo.id))

            repo.deleteEvidence(photo.id)
            assertTrue(repo.findingsForRoom(room.id).isEmpty() && repo.evidencesForRoom(room.id).isEmpty())
        }
    }
}
