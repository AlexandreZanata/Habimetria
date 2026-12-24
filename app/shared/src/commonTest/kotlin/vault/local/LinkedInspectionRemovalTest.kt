package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.Comparison
import vault.local.db.InspectionBlockReason
import vault.local.db.InspectionDeleteOutcome
import vault.local.db.InspectionRemovalPlan
import vault.local.db.LocalFinding
import vault.local.db.MirrorLink
import vault.local.db.PropertyBlockReason
import vault.local.db.PropertyDeleteOutcome
import vault.local.db.VisualDiff
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private var linkedRemovalSeq = 0

private fun linkedSession(): LocalSession {
    linkedRemovalSeq++
    val fs = FileSystem.SYSTEM
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-linked-removal-$linkedRemovalSeq").toString()
    fs.deleteRecursively(dir.toPath())
    fs.createDirectories(dir.toPath())
    return LocalSession(localDatabaseBuilder("$dir/vault.db").build(), dir, SyncMode.LOCAL_ONLY, fs)
}

private class LinkedPair(val propertyId: String, val tenancyId: String, val entryId: String, val exitId: String)

// Sealed entry plus linked exit, with one tag and one diff on the exit.
private suspend fun LocalSession.linkedPair(address: String): LinkedPair {
    val property = repository.createProperty(address)
    val tenancy = repository.createTenancy(property.id)
    val entry = repository.createInspection(tenancy.id)
    val entryRoom = repository.addRoom(entry.id, "Sala")
    db.inspectionDao().update(entry.copy(status = STATUS_SEALED))
    val exit = repository.startExitInspection(tenancy.id)
    val exitRoom = repository.roomsFor(exit.id).single()
    compare.setTag(tenancy.id, entryRoom.id, exitRoom.id, ShotCategory.WALLS, CompareTag.WEAR)
    db.visualDiffDao().insert(
        VisualDiff(
            id = "diff-${exit.id}", tenancyId = tenancy.id, exitInspectionId = exit.id,
            entryRoomId = entryRoom.id, exitRoomId = exitRoom.id, shotCategory = ShotCategory.FLOOR.name,
            entryEvidenceId = "", exitEvidenceId = "", signals = "", status = "PENDING",
            createdAtDevice = "2026-01-01T00:00:00",
        ),
    )
    return LinkedPair(property.id, tenancy.id, entry.id, exit.id)
}

class LinkedInspectionRemovalTest {

    @Test
    fun entryIsKeptUntilItsExitIsRemoved() = runTest {
        val session = linkedSession()
        val pair = session.linkedPair("Rua A, 1")

        val plan = session.inspectionRemoval.eligibility(pair.entryId)
        assertIs<InspectionRemovalPlan.Blocked>(plan)
        assertEquals(InspectionBlockReason.HAS_EXIT, plan.reason)
        val attempt = session.inspectionRemoval.delete(pair.entryId)
        assertIs<InspectionDeleteOutcome.Blocked>(attempt)
        assertEquals(InspectionBlockReason.HAS_EXIT, attempt.reason)
        assertEquals(1, session.repository.roomsFor(pair.entryId).size)

        // The way out the message promises: exit, entry, then the Property.
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(pair.exitId))
        assertNotNull(session.db.tenancyDao().get(pair.tenancyId))
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(pair.entryId))
        assertNull(session.db.tenancyDao().get(pair.tenancyId))
        assertIs<PropertyDeleteOutcome.Deleted>(session.propertyRemoval.deleteEmpty(pair.propertyId))
        session.close()
    }

    @Test
    fun removingAnExitTakesOnlyItsOwnTagsAndDiffs() = runTest {
        val session = linkedSession()
        val removed = session.linkedPair("Rua B, 2")
        val other = session.linkedPair("Rua C, 3")

        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(removed.exitId))
        assertTrue(session.compare.tagsForTenancy(removed.tenancyId).isEmpty())
        assertTrue(session.db.visualDiffDao().listForExit(removed.exitId).isEmpty())
        assertEquals(STATUS_SEALED, session.repository.getInspection(removed.entryId)!!.status)
        assertEquals(1, session.compare.tagsForTenancy(other.tenancyId).size)
        assertEquals(1, session.db.visualDiffDao().listForExit(other.exitId).size)
        // The Tenancy can start a new exit right away.
        assertEquals(1, session.repository.roomsFor(session.repository.startExitInspection(removed.tenancyId).id).size)
        session.close()
    }

    // Earlier versions kept the tags of a Room deleted from the draft exit.
    @Test
    fun tagsOfARoomThatIsGoneLeaveWithTheExit() = runTest {
        val session = linkedSession()
        val pair = session.linkedPair("Rua G, 7")
        val other = session.linkedPair("Rua H, 8")
        val entryRoom = session.repository.roomsFor(pair.entryId).single()
        session.db.comparisonDao().upsert(
            Comparison("old-tag", pair.tenancyId, entryRoom.id, "room_gone", ShotCategory.FLOOR.name, null, null, "wear", deviceNowIso()),
        )

        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(pair.exitId))
        assertTrue(session.compare.tagsForTenancy(pair.tenancyId).isEmpty())
        assertEquals(1, session.compare.tagsForTenancy(other.tenancyId).size)
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(pair.entryId))
        assertIs<PropertyDeleteOutcome.Deleted>(session.propertyRemoval.deleteEmpty(pair.propertyId))
        session.close()
    }

    @Test
    fun sealedExitIsRemovableLikeADraftOne() = runTest {
        val session = linkedSession()
        val pair = session.linkedPair("Rua D, 4")
        val exit = session.repository.getInspection(pair.exitId)!!
        session.db.inspectionDao().update(exit.copy(status = STATUS_SEALED))

        val plan = session.inspectionRemoval.eligibility(pair.exitId)
        assertIs<InspectionRemovalPlan.Ready>(plan)
        assertTrue(plan.sealed)
        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(pair.exitId))
        session.close()
    }

    @Test
    fun tenancyKnownToTheServerSurvivesItsLastInspection() = runTest {
        val session = linkedSession()
        val property = session.repository.createProperty("Rua E, 5")
        val tenancy = session.repository.createTenancy(property.id)
        val inspection = session.repository.createInspection(tenancy.id)
        session.db.mirrorLinkDao().insert(MirrorLink(tenancy.id, "remote-1", deviceNowIso()))

        assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(inspection.id))
        assertNotNull(session.db.tenancyDao().get(tenancy.id))
        val attempt = session.propertyRemoval.deleteEmpty(property.id)
        assertIs<PropertyDeleteOutcome.Blocked>(attempt)
        assertEquals(PropertyBlockReason.HAS_TENANCIES, attempt.reason)
        session.close()
    }

    @Test
    fun refusedDeleteRestoresTagsAndKeepsFiles() = runTest {
        val session = linkedSession()
        val pair = session.linkedPair("Rua F, 6")
        val exitRoom = session.repository.roomsFor(pair.exitId).single()
        val stored = session.originals.storeOriginal("linked-ev", "photo".encodeToByteArray())
        session.repository.recordEvidence(
            pair.exitId, exitRoom.id, "linked-ev.bin", "image/jpeg", stored.size, stored.sha256, evidenceId = "linked-ev",
        )
        // A Finding elsewhere holds the photo row: its delete fails midway,
        // after tags and diffs were already deleted in the transaction.
        val entryRoom = session.repository.roomsFor(pair.entryId).single()
        session.db.findingDao().insert(LocalFinding("find-x", entryRoom.id, "linked-ev", "CRACK", null))

        assertFailsWith<Exception> { session.inspectionRemoval.delete(pair.exitId) }
        assertEquals(1, session.compare.tagsForTenancy(pair.tenancyId).size)
        assertEquals(1, session.db.visualDiffDao().listForExit(pair.exitId).size)
        assertNotNull(session.repository.getInspection(pair.exitId))
        assertTrue(FileSystem.SYSTEM.exists(session.originals.originalPath("linked-ev").toPath()))
        session.close()
    }
}
