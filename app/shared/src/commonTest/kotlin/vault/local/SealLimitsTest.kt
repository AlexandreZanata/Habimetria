package vault.local

import vault.local.db.*
import kotlin.test.*

class SealLimitsTest {
    // The bound is written in three readers; this keeps the check in step.
    @Test fun photoLimitIsTheOneTheManifestReaderEnforces() {
        assertEquals(MAX_SEAL_PHOTOS, manifestSnapshot(manifest(MAX_SEAL_PHOTOS)).evidences.size)
        assertFailsWith<IllegalArgumentException> { manifestSnapshot(manifest(MAX_SEAL_PHOTOS + 1)) }
    }

    @Test fun anAcceptedSizeLeavesRoomForTheLargestReport() {
        val megabyte = 1024L * 1024
        val fourMegabytes = { count: Int -> List(count) { 4 * megabyte } }
        val largest = (1..200).last { fitsPackage(fourMegabytes(it), 0) }
        assertTrue(largest * 4 * megabyte + MAX_ORIGINAL_BYTES < MAX_PACKAGE_BYTES)
        assertFalse(fitsPackage(fourMegabytes(largest), 10 * megabyte), "the attached document counts too")
        assertTrue(estimatedPdfBytes(fourMegabytes(200)) <= MAX_ORIGINAL_BYTES)
        assertTrue(estimatedPdfBytes(fourMegabytes(2)) < 5 * megabyte)
    }

    private fun manifest(photos: Int): LocalManifest {
        val time = "2026-12-22T12:00:00Z"
        val canonical = canonicalManifestJson(ManifestInput(
            propertyId = "p", address = "Rua", tenancy = null,
            inspection = LocalInspection("i", null, "technical", STATUS_SEALED, time, time, "p"),
            rooms = listOf(LocalRoom("r", "i", "sala", "Sala", 0, "")),
            evidences = List(photos) { evidenceRow("i", "r", size = 1, sequence = it) },
            findings = emptyList(), sealedAtDevice = time,
        ))
        return LocalManifest("m", "i", MANIFEST_FORMAT_VERSION, manifestSha256(canonical), canonical, time, "k",
            SEAL_ALGORITHM, false, "s")
    }
}
