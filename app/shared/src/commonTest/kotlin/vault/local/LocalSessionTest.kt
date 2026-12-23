package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import vault.queue.CaptureStore
import vault.queue.QueueItem
import vault.queue.QueueStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private var sessionSeq = 0

private fun tempDir(prefix: String): String {
    sessionSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("$prefix-$sessionSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories(dir.toPath())
    return dir
}

class LocalSessionTest {

    @Test
    fun freshStartupNeedsNoNetworkAndFindsNothing() = runTest {
        val session = openLocalSession(tempDir("vault-sess"), SyncMode.LOCAL_ONLY)
        assertFalse(session.uploadsAllowed)
        val startup = session.startup()
        assertNull(startup.migration)
        assertEquals(0, startup.reconcile.checked)
        assertFalse(startup.reconcile.hasProblems())
        session.close()
    }

    @Test
    fun startupMigratesLegacyQueueOffline() = runTest {
        val dir = tempDir("vault-sess-mig")
        val photo = "$dir/photo.jpg"
        FileSystem.SYSTEM.write(photo.toPath()) { writeUtf8("bytes") }
        CaptureStore(FileSystem.SYSTEM, "$dir/queue")
            .enqueue(QueueItem("q1", "server-ins", "server-room", "Sala", photo))

        val session = openLocalSession(dir, SyncMode.LOCAL_ONLY)
        val startup = session.startup()
        assertEquals(1, startup.migration?.imported)
        assertEquals(1, session.repository.evidencesFor(startup.migration!!.inspectionId).size)
        assertEquals(1, startup.reconcile.checked)
        assertFalse(startup.reconcile.hasProblems())
        session.close()
    }

    @Test
    fun startupNamesMissingPhotosAndDropsPickedCopies() = runTest {
        val dir = tempDir("vault-sess-missing")
        val session = openLocalSession(dir, SyncMode.LOCAL_ONLY)
        val repo = session.repository
        val inspection = repo.createInspection(repo.createTenancy(repo.createProperty("Rua Y, 2").id).id).id
        val room = repo.addRoom(inspection, "Sala")
        for (id in listOf("ev_here", "ev_lost")) {
            val stored = session.originals.storeOriginal(id, id.encodeToByteArray())
            repo.recordEvidence(inspection, room.id, "$id.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = id)
        }
        session.originals.deleteOriginal("ev_lost")
        // Earlier Android versions picked into the first folder.
        val picked = listOf("$dir/picked/a.bin", "$dir/vault/picked/b.bin").map { it.toPath() }
        picked.forEach { path ->
            FileSystem.SYSTEM.createDirectories(path.parent!!)
            FileSystem.SYSTEM.write(path) { writeUtf8("x") }
        }

        val startup = session.startup()
        assertEquals(listOf(MissingPhoto("ev_lost", inspection)), startup.missingPhotos)
        assertEquals(listOf("ev_lost"), startup.reconcile.missingFiles)
        assertFalse(picked.any { FileSystem.SYSTEM.exists(it) })
        session.close()
    }

    @Test
    fun navigationProgressSurvivesRestart() {
        val dir = tempDir("vault-nav")
        val store = NavigationStore(FileSystem.SYSTEM, dir)
        assertEquals(NavigationProgress(), store.load())
        store.save(NavigationProgress("ins1", "room2"))
        // New instance, same dir: resume where the user stopped.
        assertEquals(NavigationProgress("ins1", "room2"), NavigationStore(FileSystem.SYSTEM, dir).load())
        store.clear()
        assertEquals(NavigationProgress(), store.load())
    }

    @Test
    fun workerGateAndIndicatorMapping() {
        assertFalse(uploadsEnabled(SyncMode.LOCAL_ONLY))
        assertTrue(uploadsEnabled(SyncMode.WITH_SERVER_SYNC))
        assertEquals(SyncIndicator.QUEUED, QueueStatus.QUEUED.toSyncIndicator())
        assertEquals(SyncIndicator.CONFIRMED, QueueStatus.CONFIRMED.toSyncIndicator())
        // Local durability never implies server confirmation.
        val local = StorageStatus(storedLocally = true, sync = SyncIndicator.LOCAL_ONLY)
        assertTrue(local.storedLocally)
    }

    @Test
    fun deleteEvidenceRemovesRowsAndFiles() = runTest {
        val session = openLocalSession(tempDir("vault-sess-del"), SyncMode.LOCAL_ONLY)
        val repo = session.repository
        val prop = repo.createProperty("Rua X, 1")
        val inspection = repo.createInspection(repo.createTenancy(prop.id).id).id
        val room = repo.addRoom(inspection, "Sala")
        val id = newLocalId("ev")
        val bytes = "photo-bytes".encodeToByteArray()
        val stored = session.originals.storeOriginal(id, bytes)
        repo.recordEvidence(
            inspection, room.id, "$id.bin", "image/jpeg",
            stored.size, stored.sha256, evidenceId = id,
        )
        session.deleteEvidence(id)
        assertNull(session.db.evidenceDao().get(id))
        assertFalse(FileSystem.SYSTEM.exists(session.originals.originalPath(id).toPath()))
        session.close()
    }

    @Test
    fun aViewStillOpenCannotBringBackADeletedPhoto() = runTest {
        lateinit var session: LocalSession
        var refusals = 0
        val dir = tempDir("vault-sess-view")
        session = openLocalSession(dir, SyncMode.LOCAL_ONLY, object : ForwardingFileSystem(FileSystem.SYSTEM) {
            // The grid asks for its thumbnail while the original goes.
            override fun delete(path: Path, mustExist: Boolean) {
                if (path.name == "ev_view.bin") session.derivatives.ensureForDisplay("ev_view", path.toString())
                if (path.name == "ev_locked.bin") { refusals++; throw IOException("file in use") }
                super.delete(path, mustExist)
            }
        })
        val repo = session.repository
        val inspection = repo.createInspection(repo.createTenancy(repo.createProperty("Rua Z, 3").id).id).id
        val room = repo.addRoom(inspection, "Sala")
        for (id in listOf("ev_view", "ev_locked")) {
            val stored = session.originals.storeOriginal(id, pdfTestPhoto())
            repo.recordEvidence(inspection, room.id, "$id.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = id)
            session.derivatives.ensureDerivatives(id, pdfTestPhoto())
            // A file in use is not a failed removal: the sweep retries it.
            session.deleteEvidence(id)
        }
        assertEquals(1, refusals)
        assertTrue(repo.evidencesFor(inspection).isEmpty())
        assertTrue(FileSystem.SYSTEM.list("$dir/vault/derivatives".toPath()).isEmpty())
        session.close()
    }
}
