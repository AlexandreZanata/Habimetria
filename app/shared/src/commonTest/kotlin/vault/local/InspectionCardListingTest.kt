package vault.local

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalInspection
import vault.local.db.LocalProperty
import vault.local.db.VaultDatabase
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private var listingSeq = 0

private fun listingDb(driver: RecordingDriver = RecordingDriver(BundledSQLiteDriver())): VaultDatabase {
    listingSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-card-listing-$listingSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories(dir.toPath())
    return localDatabaseBuilder("$dir/vault.db").setDriver(driver).build()
}

private const val DAY = "2026-03-01T10:00:00Z"

private suspend fun VaultDatabase.property(id: String, address: String, nickname: String = "") =
    propertyDao().insert(LocalProperty(id, address, nickname = nickname, createdAtDevice = DAY))

private suspend fun VaultDatabase.inspection(
    id: String,
    propertyId: String,
    created: String = DAY,
    sealed: String? = null,
    status: String = if (sealed == null) STATUS_DRAFT else STATUS_SEALED,
) = inspectionDao().insert(LocalInspection(id, null, "technical", status, created, sealed, propertyId))

private suspend fun InspectionCardRepository.ids(status: String? = null, query: String? = null) =
    cards(status, query).map { it.inspection.id }

class InspectionCardListingTest {

    @Test
    fun draftsFollowLatestPhotoAndSealedFollowConclusion() = runTest {
        val db = listingDb()
        val cards = InspectionCardRepository(db)
        db.property("p", "Rua A, 1")
        db.inspection("old-active", "p", created = "2026-01-01T10:00:00Z")
        db.inspection("new-idle", "p", created = "2026-02-01T10:00:00Z")
        db.inspection("sealed-late", "p", created = "2026-01-02T10:00:00Z", sealed = "2026-02-20T10:00:00Z")
        db.inspection("sealed-early", "p", created = "2026-01-20T10:00:00Z", sealed = "2026-01-21T10:00:00Z")
        db.inspection("sealed-undated", "p", created = "2026-02-10T10:00:00Z", status = STATUS_SEALED)
        assertEquals(listOf("new-idle", "old-active"), cards.ids(STATUS_DRAFT))

        val repo = LocalVaultRepository(db)
        for (time in listOf("2026-02-15T10:00:00Z", "2026-01-05T10:00:00Z")) {
            repo.recordEvidence(
                "old-active", null, "e.bin", "image/jpeg", 10, "aa".repeat(32), capturedAtDevice = time,
            )
        }
        assertEquals(listOf("old-active", "new-idle"), cards.ids(STATUS_DRAFT))
        assertEquals(listOf("sealed-late", "sealed-undated", "sealed-early"), cards.ids(STATUS_SEALED))
        assertEquals(
            listOf("sealed-late", "old-active", "sealed-undated", "new-idle", "sealed-early"),
            cards.ids(),
        )
        db.close()
    }

    @Test
    fun searchIgnoresCaseAccentsAndPunctuationInAddressAndNickname() = runTest {
        val db = listingDb()
        val cards = InspectionCardRepository(db)
        db.property("agua", "Rua Água Fria, 42, Apto 7 — São João")
        db.property("nick", "Rua B, 2 — Norte", nickname = "Casa da VOVÓ")
        // Accents typed as separate combining marks, as some keyboards do.
        db.property("split", "Praca\u0327a da Se\u0301, 10 — Centro")
        for (id in listOf("agua", "nick", "split")) db.inspection("i-$id", id)

        for (query in listOf("agua fria", "ÁGUA", "sao joao", "SÃO JOÃO", "fria 42", "42, apto 7", "joão água")) {
            assertEquals(listOf("i-agua"), cards.ids(query = query), query)
        }
        // The label shows the nickname, but the address still finds it.
        assertEquals(listOf("i-nick"), cards.ids(query = "vovo"))
        assertEquals(listOf("i-nick"), cards.ids(query = "rua b norte"))
        assertEquals(listOf("i-split"), cards.ids(query = "praça da sé"))
        assertEquals(emptyList(), cards.ids(query = "agua norte"))
        // Without letters or digits there is nothing to filter by.
        for (query in listOf("", "  ", "%", "_")) assertEquals(3, cards.ids(query = query).size, query)
        db.close()
    }

    @Test
    fun searchReachesTheOldestInspectionAndPagesEveryMatch() = runTest {
        val db = listingDb()
        val cards = InspectionCardRepository(db)
        // More matches than one page and than the old 999 bind limit.
        val total = 1_050
        db.property("target", "Rua Única, 1 — Centro")
        db.inspection("target", "target", created = "2020-01-01T10:00:00Z")
        repeat(total - 1) { i ->
            db.property("p$i", "Rua Comum, $i — Centro")
            db.inspection("i$i", "p$i")
        }
        assertEquals(listOf("target"), cards.ids(query = "unica"))
        assertEquals(listOf("target"), cards.ids(status = STATUS_DRAFT, query = "unica"))
        assertEquals(emptyList(), cards.ids(status = STATUS_SEALED, query = "unica"))

        val pages = (0 until total step 200).flatMap { offset ->
            cards.cards(query = "centro", limit = 200, offset = offset).map { it.inspection.id }
        }
        // Equal timestamps must neither repeat nor skip a row between pages.
        assertEquals(total, pages.size)
        assertEquals(total, pages.toSet().size)
        assertEquals("target", pages.last())
        db.close()
    }

    @Test
    fun queriesPerPageAreConstantAndNeverReadManifests() = runTest {
        val driver = RecordingDriver(BundledSQLiteDriver())
        val db = listingDb(driver)
        val cards = InspectionCardRepository(db)
        db.property("p", "Rua A, 1")
        repeat(120) { db.inspection("i$it", "p") }
        cards.cards(limit = 1, query = "rua")

        suspend fun queriesFor(limit: Int): List<String> {
            driver.executed.clear()
            assertEquals(limit, cards.cards(limit = limit, query = "rua").size)
            return driver.executed.filter { it.startsWith("SELECT") }
        }
        val single = queriesFor(1)
        assertEquals(6, single.size, single.joinToString("\n"))
        assertEquals(single.size, queriesFor(120).size)
        assertTrue(driver.executed.none { "manifests" in it })
        db.close()
    }

    @Test
    fun propertyHistoryMergesTenancyAndDirectOwnershipNewestFirst() = runTest {
        val db = listingDb()
        val repo = LocalVaultRepository(db)
        val cards = InspectionCardRepository(db)
        val property = repo.createProperty("Rua A, 1").id
        val tenancy = repo.createTenancy(property).id
        fun row(id: String, tenancyId: String?, kind: String, created: String, direct: String?) =
            LocalInspection(id, tenancyId, kind, STATUS_DRAFT, created, null, direct)
        // Older rows reach the Property only through their Tenancy.
        db.inspectionDao().insert(row("entry", tenancy, "entry", "2026-01-01T10:00:00Z", null))
        db.inspectionDao().insert(row("exit", tenancy, "exit", "2026-03-01T10:00:00Z", property))
        db.inspectionDao().insert(row("technical", null, "technical", "2026-02-01T10:00:00Z", property))
        db.property("other", "Rua B, 2")
        db.inspection("elsewhere", "other")
        // Late activity does not reorder a history.
        repo.recordEvidence("entry", null, "e.bin", "image/jpeg", 10, "aa".repeat(32))

        val history = cards.forProperty(property)
        assertEquals(listOf("exit", "technical", "entry"), history.map { it.inspection.id })
        assertTrue(history.all { it.propertyId == property })
        assertEquals(listOf(false, false, true), history.map { it.hasLinkedExit })
        assertEquals(emptyList(), cards.forProperty("ghost"))
        db.close()
    }

    // "Show more" asks for a longer list, not for the next page.
    @Test
    fun aListThatKeepsGrowingReachesEveryInspection() = runTest {
        val db = listingDb()
        db.property("p", "Rua A, 1")
        repeat(260) { db.inspection("i$it", "p") }
        val cards = InspectionCardRepository(db)
        assertEquals(260, cards.cards(status = STATUS_DRAFT, limit = 300).size)
        assertEquals(250, cards.cards(query = "rua", limit = 250).size)
        assertEquals(1, cards.cards(limit = 0).size)
        db.close()
    }
}
