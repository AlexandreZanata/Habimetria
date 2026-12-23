package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import vault.local.db.localDatabaseBuilder
import vault.queue.CaptureStore
import vault.queue.QueueItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private var migrationSeq = 0

private fun legacyDir(): String {
    migrationSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-mig-$migrationSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories(dir.toPath())
    return dir
}

private fun legacyQueue(dir: String, photos: Int): CaptureStore {
    val queue = CaptureStore(FileSystem.SYSTEM, "$dir/queue")
    for (i in 1..photos) {
        val photo = "$dir/photo-$i.jpg"
        FileSystem.SYSTEM.write(photo.toPath()) { writeUtf8("photo-$i") }
        queue.enqueue(QueueItem("q$i", "server-ins", "server-room", "Cozinha", photo))
    }
    return queue
}

class QueueMigrationTest {

    @Test
    fun migratesPhotosWithoutLossAndClearsQueue() = runTest {
        val fs = FileSystem.SYSTEM
        val dir = legacyDir()

        // Legacy queue with two real photos and one dangling reference.
        val queue = CaptureStore(fs, "$dir/queue")
        for (i in 1..2) {
            val photo = "$dir/photo-$i.jpg"
            fs.write(photo.toPath()) { writeUtf8("photo-$i-bytes-ç") }
            queue.enqueue(QueueItem("q$i", "server-ins", "server-room", "Cozinha", photo))
        }
        queue.enqueue(QueueItem("q3", "server-ins", "server-room", "Cozinha", "$dir/gone.jpg"))

        val db = localDatabaseBuilder("$dir/vault.db").build()
        val originals = OriginalStore(fs, dir)
        val report = QueueMigration(fs, dir).migrate(queue, db, originals)

        assertEquals(2, report.imported)
        assertEquals(listOf("q3"), report.missingFiles)
        // Photos land intact: same bytes, grouped under the legacy label.
        val evidences = db.evidenceDao().listForInspection(report.inspectionId)
        assertEquals(2, evidences.size)
        assertEquals(listOf(1, 2), evidences.map { it.sequence })
        for (evidence in evidences) {
            val bytes = originals.readOriginal(evidence.id)
            assertEquals(originals.sha256Of(bytes), evidence.sha256)
        }
        val rooms = db.roomDao().listForInspection(report.inspectionId)
        assertEquals(listOf("Cozinha"), rooms.map { it.label })
        assertEquals(listOf("Fotos importadas"), db.propertyDao().listAll().map { it.address })
        // Queue cleared and marker written: a restart cannot duplicate.
        assertTrue(queue.load().isEmpty())
        val second = QueueMigration(fs, dir).migrate(queue, db, originals)
        assertTrue(second.skippedAlreadyMigrated)
        assertEquals(report.inspectionId, second.inspectionId)
        assertEquals(2, db.evidenceDao().listForInspection(report.inspectionId).size)
        db.close()
    }

    @Test
    fun crashWhileCopyingPhotosLeavesNoRowsAndNoDuplicates() = runTest {
        val dir = legacyDir()
        val queue = legacyQueue(dir, photos = 3)
        val db = localDatabaseBuilder("$dir/vault.db").build()
        var writes = 0
        val dying = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                if (++writes == 3) throw IOException("process died")
                super.atomicMove(source, target)
            }
        }
        assertFailsWith<IOException> { QueueMigration(dying, dir).migrate(queue, db, OriginalStore(dying, dir)) }
        assertTrue(db.propertyDao().listAll().isEmpty())
        assertEquals(3, queue.load().size)

        val originals = OriginalStore(FileSystem.SYSTEM, dir)
        val report = QueueMigration(FileSystem.SYSTEM, dir).migrate(queue, db, originals)
        assertEquals(3, report.imported)
        assertEquals(1, db.propertyDao().listAll().size)
        assertEquals(3, FileSystem.SYSTEM.list("$dir/vault/originals".toPath()).size)
        assertTrue(!originals.reconcile(db).hasProblems())
        db.close()
    }

    @Test
    fun crashBetweenRowsAndMarkerIsRecognizedOnTheNextRun() = runTest {
        val dir = legacyDir()
        val queue = legacyQueue(dir, photos = 2)
        val items = queue.load()
        val db = localDatabaseBuilder("$dir/vault.db").build()
        val originals = OriginalStore(FileSystem.SYSTEM, dir)
        val migration = QueueMigration(FileSystem.SYSTEM, dir)
        val first = migration.migrate(queue, db, originals)
        // State a crash right after the commit leaves behind.
        FileSystem.SYSTEM.delete("$dir/vault/queue-migrated.json".toPath())
        queue.save(items)

        val second = migration.migrate(queue, db, originals)
        assertEquals(first, second)
        assertEquals(1, db.propertyDao().listAll().size)
        assertEquals(2, db.evidenceDao().listForInspection(first.inspectionId).size)
        assertTrue(migration.alreadyMigrated() && queue.load().isEmpty())
        db.close()
    }

    @Test
    fun queueWithoutAnyPhotoLeftCreatesNoEmptyProperty() = runTest {
        val dir = legacyDir()
        val queue = legacyQueue(dir, photos = 2)
        FileSystem.SYSTEM.delete("$dir/photo-1.jpg".toPath())
        FileSystem.SYSTEM.write("$dir/photo-2.jpg".toPath()) { }
        val db = localDatabaseBuilder("$dir/vault.db").build()
        val report = QueueMigration(FileSystem.SYSTEM, dir).migrate(queue, db, OriginalStore(FileSystem.SYSTEM, dir))
        assertEquals(QueueMigrationReport("", 0, listOf("q1", "q2")), report)
        assertTrue(db.propertyDao().listAll().isEmpty())
        db.close()
    }
}
