package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalEvidence
import vault.local.db.LocalInspection
import vault.local.db.LocalManifest

// File-backed session with real originals and signing, for Finding,
// comparison and Occurrence tests. Directories are unique per instance.
internal class FindingsFixture {
    private val fs = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("vault-findings")).toString()
    val session = openLocalSession(directory)
    val repo = session.repository
    val signer = platformSigner(directory)

    suspend fun property(): String = repo.createPropertyStructured("Rua das Acácias", "12", null, "Centro").id

    suspend fun entry(propertyId: String): LocalInspection =
        repo.createInspection(repo.createTenancy(propertyId).id)

    suspend fun photo(inspectionId: String, roomId: String, category: ShotCategory? = null): LocalEvidence {
        val id = newLocalId("ev")
        val stored = session.originals.storeOriginal(id, pdfTestPhoto())
        return repo.recordEvidence(
            inspectionId, roomId, "$id.bin", "image/jpeg", stored.size, stored.sha256,
            shotCategory = category, evidenceId = id,
        )
    }

    suspend fun seal(inspectionId: String): LocalManifest {
        val outcome = LocalSealer(session.db, session.originals, signer).seal(inspectionId)
        return (outcome as SealOutcome.Sealed).manifest
    }

    fun close() {
        try { session.close() } finally { fs.deleteRecursively(directory.toPath()) }
    }
}

internal suspend fun withFindings(block: suspend FindingsFixture.() -> Unit) {
    val fixture = FindingsFixture()
    try { fixture.block() } finally { fixture.close() }
}
