package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.findings.FindingPreset
import vault.local.db.LocalManifest
import vault.local.db.LocalReport
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private var cardSeq = 0

private fun cardSession(): LocalSession {
    cardSeq++
    val fs = FileSystem.SYSTEM
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-cards-$cardSeq").toString()
    fs.deleteRecursively(dir.toPath())
    fs.createDirectories(dir.toPath())
    return LocalSession(localDatabaseBuilder("$dir/vault.db").build(), dir, SyncMode.LOCAL_ONLY, fs)
}

private suspend fun LocalSession.conclude(inspectionId: String) =
    db.inspectionDao().update(repository.getInspection(inspectionId)!!.copy(status = STATUS_SEALED))

private suspend fun LocalSession.report(inspectionId: String, version: Int, status: String): String {
    val manifestId = "man-$inspectionId"
    if (db.manifestDao().get(manifestId) == null) {
        db.manifestDao().insert(
            LocalManifest(
                id = manifestId, inspectionId = inspectionId, formatVersion = 1,
                canonicalSha256 = "ab".repeat(32), canonicalJson = "{}",
                sealedAtDevice = "2026-01-01T00:00:00Z", signerKeyId = "k1",
                algorithm = "ed25519", hardwareBacked = false, signature = "sig",
            ),
        )
    }
    val id = "rep-$inspectionId-$version"
    db.reportDao().insert(
        LocalReport(
            id = id, inspectionId = inspectionId, manifestId = manifestId,
            manifestSha256 = "ab".repeat(32), status = status, pdfSha256 = null, pdfFileName = null,
            receiptSignature = null, signerKeyId = "k1", algorithm = "ed25519", hardwareBacked = false,
            createdAtDevice = "2026-01-01T00:00:00Z", completedAtDevice = null, versionNumber = version,
        ),
    )
    return id
}

class InspectionCardsTest {

    @Test
    fun cardCarriesPropertyCountsCoverageAndStep() = runTest {
        val session = cardSession()
        val repo = session.repository
        val property = repo.createPropertyStructured("Rua A", "1", null, "Centro", "Casa da praia")
        repo.setPropertyPhoto(property.id, "/covers/a.jpg")
        val inspection = repo.createInspection(repo.createTenancy(property.id).id).id
        val untouched = repo.createInspection(repo.createTenancy(property.id).id).id
        val sala = repo.addRoom(inspection, "Sala")
        val lavabo = repo.addRoom(inspection, "Lavabo")
        repo.setRoomNotApplicable(lavabo.id, setOf(ShotCategory.OPENINGS, ShotCategory.CEILING))
        val categories = listOf(ShotCategory.OVERVIEW, ShotCategory.OVERVIEW, ShotCategory.FLOOR, null)
        val photos = categories.map {
            repo.recordEvidence(inspection, sala.id, "e.bin", "image/jpeg", 10, "aa".repeat(32), shotCategory = it)
        }
        repo.recordEvidence(inspection, null, "e.bin", "image/jpeg", 10, "aa".repeat(32), shotCategory = ShotCategory.WALLS)
        repo.addFinding(sala.id, photos.last().id, FindingPreset.CRACK)
        repo.addFinding(sala.id, photos.first().id, FindingPreset.STAIN)

        val card = session.cards.card(inspection)!!
        assertEquals(property.id, card.propertyId)
        assertEquals("Casa da praia", card.propertyLabel)
        assertEquals("/covers/a.jpg", card.propertyPhotoPath)
        assertEquals(2, card.roomCount)
        assertEquals(5, card.photoCount)
        assertEquals(2, card.findingCount)
        // Repeats, uncategorized and roomless photos never add coverage.
        assertEquals(2, card.coveredShots)
        assertEquals(8, card.requiredShots)
        assertEquals(JourneyStep.PHOTOS, card.step)

        val other = session.cards.card(untouched)!!
        assertEquals(listOf(0, 0, 0, 0, 0), other.run { listOf(roomCount, photoCount, findingCount, coveredShots, requiredShots) })
        assertEquals(JourneyStep.PROPERTY, other.step)
        assertNull(session.cards.card("ghost"))
        session.close()
    }

    @Test
    fun newestReadyReportSurvivesLaterFailedVersions() = runTest {
        val session = cardSession()
        val repo = session.repository
        val tenancy = repo.createTenancy(repo.createProperty("Rua B, 2").id).id
        val finished = repo.createInspection(tenancy).id
        val pending = repo.createInspection(repo.createTenancy(repo.createProperty("Rua C, 3").id).id).id
        session.conclude(finished)
        session.conclude(pending)
        session.report(pending, 1, REPORT_FAILED)
        assertNull(session.cards.card(finished)!!.readyReportId)

        val newestReady = session.report(finished, 2, REPORT_READY)
        session.report(finished, 1, REPORT_READY)
        session.report(finished, 3, REPORT_FAILED)
        session.report(finished, 4, REPORT_RENDERING)

        val cards = session.cards.cards(status = STATUS_SEALED).associateBy { it.inspection.id }
        assertEquals(newestReady, cards.getValue(finished).readyReportId)
        // Concluded without a PDF is a normal state, not a missing card.
        assertNull(cards.getValue(pending).readyReportId)
        assertEquals(JourneyStep.REPORT, cards.getValue(pending).step)
        session.close()
    }

    @Test
    fun linkedExitIsReportedOnTheEntryOnly() = runTest {
        val session = cardSession()
        val repo = session.repository
        val property = repo.createProperty("Rua D, 4")
        val tenancy = repo.createTenancy(property.id).id
        val entry = repo.createInspection(tenancy).id
        val otherEntry = repo.createInspection(repo.createTenancy(property.id).id).id
        session.conclude(entry)
        session.conclude(otherEntry)
        assertFalse(session.cards.card(entry)!!.hasLinkedExit)

        val exit = repo.startExitInspection(tenancy).id
        assertTrue(session.cards.card(entry)!!.hasLinkedExit)
        session.conclude(exit)
        assertTrue(session.cards.card(entry)!!.hasLinkedExit)
        assertFalse(session.cards.card(exit)!!.hasLinkedExit)
        // Same Property, other Tenancy: still waiting for its own exit.
        assertFalse(session.cards.card(otherEntry)!!.hasLinkedExit)
        session.close()
    }

    @Test
    fun technicalWithoutTenancyKeepsItsArchivedProperty() = runTest {
        val session = cardSession()
        val property = session.repository.createProperty("Rua E, 5")
        val technical = session.repository.createTechnicalInspection(property.id).id
        session.propertyRemoval.archive(property.id)
        val card = session.cards.cards().single()
        assertEquals(technical, card.inspection.id)
        assertEquals(property.id to "Rua E, 5", card.propertyId to card.propertyLabel)
        assertTrue(card.propertyArchived)
        assertFalse(card.hasLinkedExit)
        session.close()
    }
}
