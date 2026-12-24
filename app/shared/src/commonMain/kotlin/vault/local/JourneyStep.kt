package vault.local

// Where an Inspection stands in the four-step journey. Derived from rows,
// never stored: a restart or a deleted photo cannot leave it stale.
enum class JourneyStep { PROPERTY, PHOTOS, REVIEW, REPORT }

// PROPERTY for a DRAFT means only the Rooms question is still open; its
// Property already exists. Gaps suggest PHOTOS but never block REVIEW, so a
// step the user chose and saved may win over this default.
fun journeyStepFor(
    status: String,
    roomCount: Int,
    photoCount: Int,
    coveredShots: Int,
    requiredShots: Int,
): JourneyStep = when {
    status == STATUS_SEALED -> JourneyStep.REPORT
    roomCount == 0 -> JourneyStep.PROPERTY
    photoCount == 0 || coveredShots < requiredShots -> JourneyStep.PHOTOS
    else -> JourneyStep.REVIEW
}
