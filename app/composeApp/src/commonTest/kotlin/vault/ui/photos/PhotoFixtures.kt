package vault.ui.photos

import vault.local.JourneySnapshot
import vault.local.JourneyStep
import vault.local.RoomProgress
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.local.db.LocalInspection
import vault.local.db.LocalRoom
import vault.local.nextShot

internal fun photo(id: String, shot: ShotCategory? = null, sequence: Int = 1) = LocalEvidence(
    id = id, inspectionId = "insp", roomId = "sala", fileName = "$id.bin", mime = "image/jpeg", size = 1, sha256 = "00",
    sequence = sequence, capturedAtDevice = "2026-12-22T18:30:00Z", origin = "capture", shotCategory = shot?.name,
    latitude = null, longitude = null, accuracyM = null, locationStatus = "UNAVAILABLE",
)

internal fun room(
    id: String,
    label: String,
    covered: Set<ShotCategory> = emptySet(),
    notApplicable: Set<ShotCategory> = emptySet(),
    photos: Int = covered.size,
    findings: Int = 0,
) = RoomProgress(
    room = LocalRoom(id, "insp", "key_$id", label, 0, ""),
    photoCount = photos,
    findingCount = findings,
    covered = covered.associateWith { 1 },
    notApplicable = notApplicable,
    missing = ShotCategory.entries.filter { it !in covered && it !in notApplicable },
    preview = null,
)

internal fun snapshot(vararg rooms: RoomProgress) = nextShot(rooms.toList()).let { next ->
    JourneySnapshot(
        inspection = LocalInspection("insp", null, "entry", "DRAFT", "2026-12-22T18:00:00Z", null),
        propertyId = null, propertyLabel = "Rua das Flores, 120", rooms = rooms.toList(),
        photoCount = rooms.sumOf { it.photoCount }, findingCount = rooms.sumOf { it.findingCount },
        step = JourneyStep.PHOTOS, nextRoomId = next?.roomId, nextCategory = next?.category,
    )
}

internal val allShots = ShotCategory.entries.toSet()
