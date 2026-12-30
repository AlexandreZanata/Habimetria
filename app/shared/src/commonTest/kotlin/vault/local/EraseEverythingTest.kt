package vault.local

import androidx.room.useWriterConnection
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import vault.findings.FindingPreset
import vault.local.db.AiSuggestion
import vault.local.db.LocalReport
import vault.local.db.LocalRoomPreset
import vault.local.db.MirrorLink
import vault.local.db.TrustedIssuer
import vault.local.db.VaultDatabase
import vault.local.db.VisualDiff
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val STREET = "Rua do Segredo Apagado"

private var eraseSeq = 0

private fun eraseSession(fs: FileSystem = FileSystem.SYSTEM): LocalSession {
    eraseSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-erase-$eraseSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories("$dir/vault".toPath())
    return openLocalSession(dir, SyncMode.LOCAL_ONLY, fs)
}

private fun LocalSession.put(path: String): Path {
    val target = "$filesDir/$path".toPath()
    FileSystem.SYSTEM.createDirectories(target.parent!!)
    FileSystem.SYSTEM.write(target) { writeUtf8("x") }
    return target
}

// Read from the schema itself, so a table added later cannot be missed.
private suspend fun VaultDatabase.rowsPerTable(): Map<String, Long> = useWriterConnection { connection ->
    val tables = connection.usePrepared(
        "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_master%'",
    ) { statement -> buildList { while (statement.step()) add(statement.getText(0)) } }
    tables.associateWith { table ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") { it.step(); it.getLong(0) }
    }
}

private suspend fun LocalSession.fillEveryTable() {
    val property = repository.createPropertyStructured(STREET, "7", null, "Centro")
    val tenancy = repository.createTenancy(property.id)
    val entry = repository.createInspection(tenancy.id)
    val room = repository.addRoom(entry.id, "Sala")
    val stored = originals.storeOriginal("ev_erase", pdfTestPhoto())
    repository.recordEvidence(entry.id, room.id, "ev_erase.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = "ev_erase")
    derivatives.ensureDerivatives("ev_erase", pdfTestPhoto())
    repository.addFinding(room.id, "ev_erase", FindingPreset.CRACK, "trinca")
    ReportDetailsRepository(db).save(entry.id, ReportDetails(authorName = "Ana"))
    val manifest = (sealer.seal(entry.id) as SealOutcome.Sealed).manifest
    db.reportDao().insert(
        LocalReport(
            "rep_erase", entry.id, manifest.id, manifest.canonicalSha256, REPORT_READY, null, null, null,
            manifest.signerKeyId, SEAL_ALGORITHM, false, deviceNowIso(), null,
        ),
    )
    val exitRoom = repository.roomsFor(repository.startExitInspection(tenancy.id).id).single()
    compare.setTag(tenancy.id, room.id, exitRoom.id, ShotCategory.WALLS, CompareTag.WEAR)
    db.visualDiffDao().insert(
        VisualDiff("d", tenancy.id, exitRoom.inspectionId, room.id, exitRoom.id, "FLOOR", "", "", "", "PENDING", deviceNowIso()),
    )
    db.aiSuggestionDao().insert(AiSuggestion("s", entry.id, room.id, "", "COVERAGE_GAP", "FLOOR", "PENDING", deviceNowIso()))
    val occurrence = occurrences.createOccurrence(property.id, "Goteira", null)
    occurrences.attachPhoto(occurrence.id, "a.bin", "image/jpeg", 1, "00")
    db.mirrorLinkDao().insert(MirrorLink("local", "remote", deviceNowIso()))
    db.trustDao().upsert(TrustedIssuer("key", "Ana", "PINNED", deviceNowIso()))
    db.roomPresetDao().insert(LocalRoomPreset("p", "Sala", 0))
    findingProblems.listActive()
}

// Raw bytes, because a deleted row can stay readable in a free page.
private fun LocalSession.databaseFilesMention(text: String): Boolean =
    FileSystem.SYSTEM.list("$filesDir/vault".toPath()).filter { it.name.startsWith("vault.db") }
        .any { file -> FileSystem.SYSTEM.read(file) { readByteString() }.indexOf(text.encodeUtf8()) >= 0 }

private val PERSONAL_FILES = listOf(
    "vault/reports/rep_erase.pdf", "vault/packages/rep_erase/report.pdf", "vault/declarations/rep_erase/i.json",
    "vault/property_covers/p.bin", "vault/responsibility/r.bin", "vault/pending/ev.jpg", "vault/imports/x/report.pdf",
    "vault/author_profile.json", "vault/progress.json", "vault/home-banner-hidden", "vault/some-future-file.json",
    "picked/certificate.bin", "photos/legacy.jpg", "queue/queue.json", "report-abc.pdf",
)

class EraseEverythingTest {

    @Test
    fun nothingAboutTheUserStaysAndTheKeyDoes() = runTest {
        val session = eraseSession()
        session.fillEveryTable()
        assertEquals(emptyList(), session.db.rowsPerTable().filterValues { it == 0L }.keys.toList())
        PERSONAL_FILES.forEach(session::put)
        val keyId = session.signer.keyId
        assertTrue(session.databaseFilesMention(STREET))

        session.eraseEverything.eraseAll()

        assertEquals(emptyList(), session.db.rowsPerTable().filterValues { it != 0L }.keys.toList())
        val left = FileSystem.SYSTEM.listRecursively(session.filesDir.toPath()).map { it.name }
            .filterNot { it.startsWith("vault.db") }.toSet()
        assertEquals(setOf("vault", "seal-key.pk8", "seal-key.pub"), left)
        assertEquals(keyId, platformSigner(session.filesDir).keyId)
        assertFalse(session.databaseFilesMention(STREET))

        // Idempotent, and the same session goes on working.
        session.eraseEverything.eraseAll()
        val startup = session.startup()
        assertEquals(null, startup.migration)
        assertFalse(startup.reconcile.hasProblems())
        session.fillEveryTable()
        session.close()
    }

    @Test
    fun failedTransactionTouchesNoFile() = runTest {
        val session = eraseSession()
        val photo = session.put("vault/originals/ev.bin")
        session.close()
        assertFailsWith<Exception> { session.eraseEverything.eraseAll() }
        assertTrue(FileSystem.SYSTEM.exists(photo))
        assertFalse(FileSystem.SYSTEM.exists("${session.filesDir}/vault/erase-started".toPath()))
    }

    @Test
    fun stubbornFileIsReportedAndARepeatFinishes() = runTest {
        var locked = true
        val session = eraseSession(object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun delete(path: Path, mustExist: Boolean) {
                if (locked && path.name == "ev.bin") throw IOException("file in use")
                super.delete(path, mustExist)
            }
        })
        val photo = session.put("vault/originals/ev.bin")
        val profile = session.put("vault/author_profile.json")
        assertFailsWith<LocalStoreException> { session.eraseEverything.eraseAll() }
        assertFalse(FileSystem.SYSTEM.exists(profile))
        locked = false
        session.eraseEverything.eraseAll()
        assertFalse(FileSystem.SYSTEM.exists(photo))
        session.close()
    }

    @Test
    fun startupFinishesAnEraseCutShortAfterItsRows() = runTest {
        val session = eraseSession()
        ThemePreference(FileSystem.SYSTEM, session.filesDir).save(ThemeMode.DARK)
        val left = listOf("vault/erase-started", "vault/originals/ev.bin", "vault/author_profile.json").map(session::put)
        assertEquals(ThemeMode.LIGHT, session.theme.mode.value)
        session.startup()
        assertEquals(ThemeMode.LIGHT, session.theme.mode.value)
        assertEquals(emptyList(), left.filter { FileSystem.SYSTEM.exists(it) })
        session.close()
    }

    // Without a Property nothing tells whether the commit happened.
    @Test
    fun startupErasesTheRowsTooWhenNoPropertyIsLeft() = runTest {
        val session = eraseSession()
        session.db.trustDao().upsert(TrustedIssuer("key", STREET, "PINNED", deviceNowIso()))
        session.db.roomPresetDao().insert(LocalRoomPreset("p", "Sala", 0))
        val marker = session.put("vault/erase-started")
        session.startup()
        assertEquals(emptyList(), session.db.rowsPerTable().filterValues { it != 0L }.keys.toList())
        assertFalse(session.databaseFilesMention(STREET))
        assertFalse(FileSystem.SYSTEM.exists(marker))
        session.close()
    }

    @Test
    fun startupErasesNothingWhenTheRowsWereNeverCommitted() = runTest {
        val session = eraseSession()
        session.fillEveryTable()
        val before = session.db.rowsPerTable()
        ThemePreference(FileSystem.SYSTEM, session.filesDir).save(ThemeMode.SYSTEM)
        val marker = session.put("vault/erase-started")
        assertEquals(ThemeMode.LIGHT, session.theme.mode.value)
        session.startup()
        assertEquals(ThemeMode.SYSTEM, session.theme.mode.value)
        assertEquals(before, session.db.rowsPerTable())
        assertTrue(FileSystem.SYSTEM.exists(session.originals.originalPath("ev_erase").toPath()))
        assertFalse(FileSystem.SYSTEM.exists(marker))
        session.close()
    }
}
