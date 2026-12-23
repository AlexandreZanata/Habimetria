package vault.local

import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import vault.local.db.InspectionDeleteOutcome
import vault.local.db.InspectionReportDetails
import vault.local.db.LocalManifest
import vault.local.db.LocalReport
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private var removalFilesSeq = 0

private fun filesSession(wrap: (FileSystem) -> FileSystem = { it }): LocalSession {
    removalFilesSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-removal-files-$removalFilesSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories(dir.toPath())
    return LocalSession(localDatabaseBuilder("$dir/vault.db").build(), dir, SyncMode.LOCAL_ONLY, wrap(FileSystem.SYSTEM))
}

private fun LocalSession.put(path: String): Path {
    val target = "$filesDir/vault/$path".toPath()
    FileSystem.SYSTEM.createDirectories(target.parent!!)
    FileSystem.SYSTEM.write(target) { writeUtf8("x") }
    return target
}

private suspend fun LocalSession.inspectionWithPhotos(vararg evidenceIds: String): String {
    val property = repository.createProperty("Rua A, 1")
    val inspection = repository.createInspection(repository.createTenancy(property.id).id).id
    val room = repository.addRoom(inspection, "Sala")
    for (id in evidenceIds) {
        val stored = originals.storeOriginal(id, "photo-$id".encodeToByteArray())
        repository.recordEvidence(inspection, room.id, "$id.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = id)
    }
    return inspection
}

private suspend fun LocalSession.addReport(inspectionId: String, reportId: String) {
    val manifest = LocalManifest(
        id = "man-$reportId", inspectionId = inspectionId, formatVersion = 1, canonicalSha256 = "ab".repeat(32),
        canonicalJson = "{}", sealedAtDevice = "2026-01-01T00:00:00", signerKeyId = "k1",
        algorithm = "ed25519", hardwareBacked = false, signature = "sig",
    )
    db.manifestDao().insert(manifest)
    db.reportDao().insert(
        LocalReport(
            id = reportId, inspectionId = inspectionId, manifestId = manifest.id,
            manifestSha256 = manifest.canonicalSha256, status = REPORT_READY, pdfSha256 = "cd".repeat(32),
            pdfFileName = "$reportId.pdf", receiptSignature = "rsig", signerKeyId = "k1", algorithm = "ed25519",
            hardwareBacked = false, createdAtDevice = "2026-01-01T00:00:00", completedAtDevice = null,
        ),
    )
}

private suspend fun LocalSession.attachDocument(inspectionId: String, documentId: String): Path {
    val details = ReportDetails(responsibilityDocument = ResponsibilityDocument(documentId, "art.pdf", 1, "0".repeat(64)))
    val json = reportDetailsJson.encodeToString(ReportDetails.serializer(), details)
    db.inspectionReportDetailsDao().save(InspectionReportDetails(inspectionId, json))
    return put("responsibility/$documentId.bin")
}

private fun exists(path: Path) = FileSystem.SYSTEM.exists(path)

class InspectionRemovalFilesTest {

    @Test
    fun everyFileOfTheReportGoesAndANeighbourStays() = runTest {
        val session = filesSession()
        val inspection = session.inspectionWithPhotos("ev1")
        session.addReport(inspection, "rep-a")
        val own = listOf(
            "reports/rep-a.pdf", "reports/rep-a-receipt.json", "reports/rep-a-external-pades.pdf",
            "reports/rep-a-external-govbr.pdf", "reports/rep-a-external-timestamp.rfc3161-token",
            "packages/rep-a/report.pdf", "packages/rep-a.zip", "packages/rep-a.tmp/report.pdf",
            "declarations/rep-a/declarations-index.json",
        ).map(session::put) + session.attachDocument(inspection, "responsibility_a")
        val neighbour = listOf("reports/rep-ab.pdf", "reports/rep-ab-external-pades.pdf", "packages/rep-ab/report.pdf")
            .map(session::put)

        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(inspection))
        assertEquals(emptyList(), own.filter(::exists))
        assertEquals(neighbour, neighbour.filter(::exists))
        session.close()
    }

    @Test
    fun documentStillBoundElsewhereIsKept() = runTest {
        val session = filesSession()
        val first = session.inspectionWithPhotos()
        val second = session.inspectionWithPhotos()
        session.attachDocument(first, "responsibility_shared")
        val document = session.attachDocument(second, "responsibility_shared")

        session.inspectionRemoval.delete(first)
        assertTrue(exists(document))
        session.inspectionRemoval.delete(second)
        assertFalse(exists(document))
        session.close()
    }

    @Test
    fun unreadableReportDetailsDoNotBlockRemoval() = runTest {
        val session = filesSession()
        val inspection = session.inspectionWithPhotos("ev1")
        session.db.inspectionReportDetailsDao().save(InspectionReportDetails(inspection, "{broken"))
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(inspection))
        assertNull(session.repository.getInspection(inspection))
        session.close()
    }

    @Test
    fun removalWaitsForTheRunningReportWithoutBlockingCapture() = runTest {
        val session = filesSession()
        val inspection = session.inspectionWithPhotos("ev1")
        val other = session.inspectionWithPhotos()
        reportArtifactLock.lock()
        val removal = async { session.inspectionRemoval.delete(inspection) }
        testScheduler.runCurrent()
        // Draft writes go on while the removal is parked outside.
        session.repository.addRoom(other, "Cozinha")
        assertNotNull(session.repository.getInspection(inspection))
        reportArtifactLock.unlock()
        assertIs<InspectionDeleteOutcome.Deleted>(removal.await())
        session.close()
    }

    @Test
    fun oneStubbornFileNeitherFailsTheRemovalNorHidesTheOthers() = runTest {
        val session = filesSession { system ->
            object : ForwardingFileSystem(system) {
                override fun delete(path: Path, mustExist: Boolean) {
                    if (path.name == "ev1.bin") throw IOException("file in use")
                    super.delete(path, mustExist)
                }
            }
        }
        val inspection = session.inspectionWithPhotos("ev1", "ev2")
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(inspection))
        assertTrue(exists(session.originals.originalPath("ev1").toPath()))
        assertFalse(exists(session.originals.originalPath("ev2").toPath()))
        session.close()
    }

    @Test
    fun confirmedRemovalFinishesAfterItsScreenIsGone() = runTest {
        var screen: Job? = null
        val session = filesSession { system ->
            object : ForwardingFileSystem(system) {
                override fun delete(path: Path, mustExist: Boolean) {
                    screen?.cancel()
                    super.delete(path, mustExist)
                }
            }
        }
        val inspection = session.inspectionWithPhotos("ev1", "ev2")
        val document = session.attachDocument(inspection, "responsibility_a")
        val job = launch {
            screen = coroutineContext.job
            session.inspectionRemoval.delete(inspection)
        }
        job.join()
        assertTrue(job.isCancelled)
        assertNull(session.repository.getInspection(inspection))
        assertFalse(exists(session.originals.originalPath("ev2").toPath()))
        // Looked up in the database after the cancellation.
        assertFalse(exists(document))
        session.close()
    }
}
