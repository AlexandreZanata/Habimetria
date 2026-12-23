package vault.local

import kotlinx.coroutines.test.runTest
import vault.findings.FindingPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A problem photo is an Evidence without a shot category. It is sealed
// and printed like any other photo and never counts as coverage.
class ProblemPhotoTest {

    @Test
    fun problemPhotoNeverCountsAsCoverage() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            assertNull(photo.shotCategory)
            repo.addFinding(room.id, photo.id, FindingPreset.CRACK)

            assertEquals(ShotCategory.all(), session.coverage.missingCategories(room.id))
            assertEquals(0, session.coverage.inspectionCoverage(inspection))
            photo(inspection, room.id, ShotCategory.OVERVIEW)
            assertEquals(20, session.coverage.inspectionCoverage(inspection))
        }
    }

    @Test
    fun sealedManifestAndPdfCarryAPhotoWithoutCategory() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            repo.addFinding(room.id, photo.id, FindingPreset.CRACK, "junto ao rodapé")
            val manifest = seal(inspection)

            assertTrue(manifest.canonicalJson.contains("\"shotCategory\":null"))
            val snapshot = manifestSnapshot(manifest)
            assertNull(snapshot.evidences.single().shotCategory)
            assertEquals(0, snapshotCoverage(snapshot, snapshot.rooms.single()))

            val renderer = FreeLocalPlanRenderer()
            val report = ReportGenerator(
                session.db, session.filesDir, session.originals, session.derivatives, signer,
            ).generate(inspection, renderer)
            assertEquals(REPORT_READY, report.status)
            assertEquals(listOf(photo.id), renderer.photoIds)
            val printed = renderer.text.joinToString("\n")
            assertTrue(printed.contains("E01 / DETALHE DO PROBLEMA"))
            assertTrue(printed.contains("Categoria da foto: Detalhe do problema"))
            assertTrue(printed.contains("TRINCA"))
            assertFalse(Regex("\\bnull\\b", RegexOption.IGNORE_CASE).containsMatchIn(printed))
        }
    }
}
