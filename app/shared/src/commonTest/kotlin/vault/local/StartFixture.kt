package vault.local

import androidx.room.execSQL
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalInspection

internal val startAddress = AddressParts("Rua das Flores", "42", "Apto 101", "Centro")

internal suspend fun withStartSession(block: suspend (LocalSession) -> Unit) {
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("vault-start")).toString()
    val session = openLocalSession(dir)
    try { block(session) } finally {
        session.close()
        FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    }
}

// Only the DRAFT/SEALED state matters here; the seal pipeline itself is
// covered by LocalSealTest.
internal suspend fun LocalSession.markSealed(inspectionId: String, at: String = "2026-12-01T10:00:00Z") {
    val row = requireNotNull(db.inspectionDao().get(inspectionId))
    db.inspectionDao().update(row.copy(status = STATUS_SEALED, sealedAtDevice = at))
}

internal suspend fun LocalSession.sealedEntry(vararg rooms: String): LocalInspection {
    val started = starter.start(JourneyStartRequest(PropertyChoice.New(startAddress), "entry", rooms.toList()))
    markSealed(started.inspectionId)
    return requireNotNull(repository.getInspection(started.inspectionId))
}

// Rows per table touched by a start, to prove that a failure left nothing.
internal suspend fun LocalSession.startRows(): Map<String, Long> = db.useReaderConnection { connection ->
    listOf("properties", "tenancies", "inspections", "rooms", "inspection_report_details").associateWith { table ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") { it.step(); it.getLong(0) }
    }
}

// Storage that refuses one write, as a full disk or a crash would.
internal suspend fun LocalSession.whileFailing(write: String, condition: String = "1", block: suspend () -> Unit) {
    db.useWriterConnection {
        it.execSQL("CREATE TRIGGER refused BEFORE $write WHEN $condition BEGIN SELECT RAISE(ABORT, 'refused'); END")
    }
    try { block() } finally { db.useWriterConnection { it.execSQL("DROP TRIGGER refused") } }
}
