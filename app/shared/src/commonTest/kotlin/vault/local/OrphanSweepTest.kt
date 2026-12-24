package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileMetadata
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toPath
import vault.local.db.InspectionReportDetails
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

private var sweepSeq = 0

// The session sweeps by the real clock, so its files must look old.
private object AncientFiles : ForwardingFileSystem(FileSystem.SYSTEM) {
    override fun metadataOrNull(path: Path): FileMetadata? =
        super.metadataOrNull(path)?.copy(lastModifiedAtMillis = 1_000L)
}

private const val HOUR_MS = 60L * 60 * 1000

private fun sweepSession(fs: FileSystem = FileSystem.SYSTEM): LocalSession {
    sweepSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-sweep-$sweepSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories(dir.toPath())
    return LocalSession(localDatabaseBuilder("$dir/vault.db").build(), dir, SyncMode.LOCAL_ONLY, fs)
}

// Reading the clock ahead makes everything on disk that much older.
private fun LocalSession.sweepAfter(hours: Int) =
    OrphanSweep(db, FileSystem.SYSTEM, filesDir) { Clock.System.now().toEpochMilliseconds() + hours * HOUR_MS }

private fun LocalSession.put(path: String): Path {
    val target = "$filesDir/$path".toPath()
    FileSystem.SYSTEM.createDirectories(target.parent!!)
    FileSystem.SYSTEM.write(target) { writeUtf8("x") }
    return target
}

private suspend fun LocalSession.photo(id: String): String {
    val inspection = repository.createInspection(repository.createTenancy(repository.createProperty("Rua A, 1").id).id).id
    val room = repository.addRoom(inspection, "Sala")
    val stored = originals.storeOriginal(id, "photo-$id".encodeToByteArray())
    repository.recordEvidence(inspection, room.id, "$id.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = id)
    return inspection
}

private fun List<Path>.present() = filter { FileSystem.SYSTEM.exists(it) }

class OrphanSweepTest {

    @Test
    fun onlyOldPhotosWithoutAnOwnerGo() = runTest {
        val session = sweepSession()
        session.photo("ev_live")
        val occurrence = session.occurrences.createOccurrence(session.repository.listProperties().single().id, "Goteira", null)
        val attached = session.originals.storeOriginal("att_live", "leak".encodeToByteArray())
        session.occurrences.attachPhoto(
            occurrence.id, "att_live.bin", "image/jpeg", attached.size, attached.sha256, attachmentId = "att_live",
        )
        val pending = "${session.filesDir}/vault/pending/ev_pending.jpg"
        val kept = listOf("ev_live.bin", "att_live.bin").map { "${session.filesDir}/vault/originals/$it".toPath() } + listOf(
            "vault/derivatives/ev_live_thumb.jpg", "vault/derivatives/att_live_preview.jpg",
            "vault/originals/ev_pending.bin", "vault/derivatives/ev_pending_thumb.jpg",
            "vault/originals/unknown-name.txt",
        ).map(session::put)
        val orphans = listOf(
            "vault/originals/ev_gone.bin", "vault/originals/ev_half.bin.tmp",
            "vault/derivatives/ev_gone_thumb.jpg", "vault/derivatives/ev_gone_preview.jpg",
        ).map(session::put)

        assertEquals(0, session.sweepAfter(hours = 23).sweep(setOf(pending)))
        assertEquals(orphans, orphans.present())
        assertEquals(orphans.size, session.sweepAfter(hours = 25).sweep(setOf(pending)))
        assertEquals(emptyList(), orphans.present())
        assertEquals(kept, kept.present())
        assertTrue(!session.originals.reconcile(session.db).hasProblems())
        session.close()
    }

    @Test
    fun filesOfRemovedReportsDocumentsAndCoversGo() = runTest {
        val session = sweepSession()
        val inspection = session.photo("ev_live")
        val property = session.repository.listProperties().single().id
        val details = ReportDetails(responsibilityDocument = ResponsibilityDocument("resp_live", "art.pdf", 1, "0".repeat(64)))
        session.db.inspectionReportDetailsDao().save(
            InspectionReportDetails(inspection, reportDetailsJson.encodeToString(ReportDetails.serializer(), details)),
        )
        val kept = listOf("vault/responsibility/resp_live.bin", "vault/property_covers/$property.bin").map(session::put)
        val orphans = listOf(
            "vault/reports/rep_gone.pdf", "vault/reports/rep_gone-receipt.json",
            "vault/reports/rep_gone-external-pades.pdf", "vault/packages/rep_gone.zip",
            "vault/responsibility/resp_gone.bin", "vault/property_covers/prop_gone.bin",
        ).map(session::put)
        val folder = session.put("vault/packages/rep_gone/report.pdf")

        assertEquals(orphans.size + 1, session.sweepAfter(hours = 25).sweep())
        assertEquals(emptyList(), (orphans + folder).present())
        assertEquals(kept, kept.present())
        session.close()
    }

    @Test
    fun abandonedPickedAndImportedCopiesGo() = runTest {
        val session = sweepSession()
        val copies = listOf("picked/a.bin", "vault/picked/b.bin", "vault/imports/package_1/report.pdf").map(session::put)
        val inUse = session.put("picked/c.bin")
        assertEquals(3, session.sweepAfter(hours = 25).sweep(setOf(inUse.toString())))
        assertEquals(listOf(inUse), (copies + inUse).present())
        session.close()
    }

    @Test
    fun sessionNeverSweepsAfterAFailedQueueImport() = runTest {
        val session = sweepSession(AncientFiles)
        val queue = session.put("queue/queue.json")
        val orphan = session.put("vault/originals/ev_gone.bin")

        val failed = session.startup()
        assertTrue(failed.migrationError != null)
        assertEquals(0, session.sweepOrphans(failed))
        assertEquals(listOf(orphan), listOf(orphan).present())

        FileSystem.SYSTEM.delete(queue)
        assertEquals(1, session.sweepOrphans(session.startup()))
        assertEquals(emptyList(), listOf(orphan).present())
        session.close()
    }

    @Test
    fun sessionKeepsTheOriginalOfAPendingShot() = runTest {
        val session = sweepSession(AncientFiles)
        session.intake.pending.begin(PendingCapture("ev_shot", CaptureTarget.INSPECTION, "ins_1", startedAtDevice = "2026-01-01T00:00:00Z"))
        val original = session.put("vault/originals/ev_shot.bin")
        assertEquals(0, session.sweepOrphans(session.startup()))
        assertEquals(listOf(original), listOf(original).present())
        session.close()
    }
}
