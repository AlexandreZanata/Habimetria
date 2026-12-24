package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals

class JourneyStepTest {

    private fun draft(rooms: Int, photos: Int, covered: Int, required: Int) =
        journeyStepFor(STATUS_DRAFT, rooms, photos, covered, required)

    @Test
    fun draftStepFollowsRoomsPhotosAndGaps() {
        assertEquals(JourneyStep.PROPERTY, draft(rooms = 0, photos = 0, covered = 0, required = 0))
        // A photo without a Room does not answer the Rooms question.
        assertEquals(JourneyStep.PROPERTY, draft(rooms = 0, photos = 1, covered = 0, required = 0))
        assertEquals(JourneyStep.PHOTOS, draft(rooms = 2, photos = 0, covered = 0, required = 10))
        assertEquals(JourneyStep.PHOTOS, draft(rooms = 2, photos = 40, covered = 9, required = 10))
        assertEquals(JourneyStep.REVIEW, draft(rooms = 2, photos = 10, covered = 10, required = 10))
    }

    @Test
    fun nothingApplicableStillNeedsOnePhotoBeforeReview() {
        assertEquals(JourneyStep.PHOTOS, draft(rooms = 1, photos = 0, covered = 0, required = 0))
        assertEquals(JourneyStep.REVIEW, draft(rooms = 1, photos = 1, covered = 0, required = 0))
    }

    @Test
    fun sealedIsAlwaysTheReportStepEvenWithGaps() {
        assertEquals(JourneyStep.REPORT, journeyStepFor(STATUS_SEALED, 0, 0, 0, 0))
        assertEquals(JourneyStep.REPORT, journeyStepFor(STATUS_SEALED, 2, 1, 1, 10))
    }
}
