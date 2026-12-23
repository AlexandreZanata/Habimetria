package vault.local

import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import kotlin.test.*

class SealEligibilityTest {
    private val fixture = FinishFixture()
    private val sealer = fixture.session.sealer

    @AfterTest fun close() = fixture.close()

    private suspend fun row(inspectionId: String, roomId: String?, size: Long, sequence: Int) {
        fixture.session.db.evidenceDao().insert(evidenceRow(inspectionId, roomId, size, sequence))
    }

    private suspend fun assertStaysDraft(inspectionId: String, reason: String) {
        val blocked = assertFailsWith<SealBlockedException> { sealer.seal(inspectionId) }
        assertTrue(blocked.reasons.any { it.startsWith(reason) }, "${blocked.reasons}")
        assertEquals(blocked.reasons, blocked.eligibility?.reasons)
        assertEquals(STATUS_DRAFT, fixture.status(inspectionId))
        assertNull(fixture.manifest(inspectionId))
    }

    @Test fun quickAnswerAgreesWithTheFullCheckAndOpensNoFile() = runTest {
        val inspection = fixture.draft(photos = 2)
        assertEquals(sealer.assess(inspection), sealer.quickAssess(inspection))
        assertTrue(sealer.quickAssess(inspection).canSeal)

        val lost = fixture.repository.evidencesFor(inspection).first().id
        fixture.fs.delete(fixture.session.originals.originalPath(lost).toPath())
        assertTrue(sealer.quickAssess(inspection).canSeal)
        assertEquals(listOf(lost), sealer.assess(inspection).unreadable)
        assertStaysDraft(inspection, SEAL_UNREADABLE)
    }

    @Test fun photosWithoutAValidRoomAreNamed() = runTest {
        val inspection = fixture.draft(photos = 1)
        row(inspection, roomId = null, size = 10, sequence = 90)
        assertEquals(listOf("row_90"), sealer.quickAssess(inspection).withoutRoom)
        assertStaysDraft(inspection, "$SEAL_WITHOUT_ROOM:1")
    }

    @Test fun moreThanAPackageCanHoldIsRefusedBeforeSealing() = runTest {
        val inspection = fixture.draft(photos = 1)
        val room = fixture.repository.roomsFor(inspection).single().id
        repeat(9) { row(inspection, room, MAX_ORIGINAL_BYTES, 100 + it) }
        assertTrue(sealer.quickAssess(inspection).canSeal, "450 MB in few photos still fits")
        row(inspection, room, MAX_ORIGINAL_BYTES, 200)
        assertEquals(listOf(SEAL_PACKAGE_SIZE), sealer.quickAssess(inspection).reasons)
        assertStaysDraft(inspection, SEAL_PACKAGE_SIZE)
    }

    @Test fun anOversizedPhotoIsNamedWithoutOpeningIt() = runTest {
        val inspection = fixture.draft(photos = 1)
        row(inspection, fixture.repository.roomsFor(inspection).single().id, MAX_ORIGINAL_BYTES + 1, 90)
        assertEquals(listOf("row_90"), sealer.quickAssess(inspection).unreadable)
    }

    @Test fun moreThanTheManifestHoldsIsRefused() = runTest {
        val inspection = fixture.draft(photos = 1)
        val room = fixture.repository.roomsFor(inspection).single().id
        repeat(MAX_SEAL_PHOTOS - 1) { row(inspection, room, 1, 2_000 + it) }
        assertTrue(sealer.quickAssess(inspection).canSeal)
        row(inspection, room, 1, 9_000)
        assertEquals(listOf(SEAL_TOO_MANY_PHOTOS), sealer.quickAssess(inspection).reasons)
    }

    @Test fun missingReportDataIsListedFieldByField() = runTest {
        val inspection = fixture.draft(photos = 1, technical = true)
        val eligibility = sealer.quickAssess(inspection)
        assertEquals(listOf(SEAL_REPORT_DETAILS), eligibility.reasons)
        assertEquals(ReportDetails(profile = "technical").issues("technical"), eligibility.reportIssues)
        assertStaysDraft(inspection, SEAL_REPORT_DETAILS)
        assertEquals(emptyList(), sealer.quickAssess(fixture.draft(photos = 1)).reportIssues)
    }

    @Test fun aDamagedResponsibilityDocumentPointsToItsField() = runTest {
        val inspection = fixture.draft(photos = 1)
        val source = "${fixture.directory}/art.pdf".toPath()
        fixture.fs.write(source) { writeUtf8("%PDF-synthetic") }
        val documents = ResponsibilityDocuments(fixture.directory)
        val attached = documents.attach(fixture.session.db, inspection, source.toString(), "art.pdf").responsibilityDocument!!
        assertTrue(sealer.assess(inspection).canSeal)
        fixture.fs.write(documents.path(attached.id).toPath()) { writeUtf8("%PDF-tampered!") }
        assertEquals(listOf(ReportIssue(ReportField.RESPONSIBILITY_DOCUMENT, ReportIssueKind.INVALID)),
            sealer.assess(inspection).reportIssues)
        assertStaysDraft(inspection, SEAL_REPORT_DETAILS)
    }
}
