package vault.ui.home

import vault.local.CaptureTarget
import vault.local.PendingCapture
import vault.local.RecoveredPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecoveredPhotosTextTest {
    @Test
    fun nothingRecoveredSaysNothing() = assertNull(HomeStrings.recovered(emptyList()))

    @Test
    fun namesTheRoomsOnce() = assertEquals(
        "Recuperamos 3 fotos em Sala e Cozinha.",
        HomeStrings.recovered(listOf(photo("Sala"), photo("Cozinha"), photo("Sala"))),
    )

    @Test
    fun aPhotoWithoutRoomIsStillAnnounced() =
        assertEquals("Recuperamos 1 foto.", HomeStrings.recovered(listOf(photo(null))))

    @Test
    fun aRefusedPhotoNeverHidesTheSavedOnes() = assertEquals(
        "Recuperamos 1 foto em Sala. Uma foto tirada antes de fechar o aplicativo não pôde ser salva. " +
            "Confira a vistoria e tire de novo.",
        HomeStrings.recovered(listOf(photo("Sala"), photo("Sala", stored = false))),
    )

    private fun photo(room: String?, stored: Boolean = true) = RecoveredPhoto(
        PendingCapture("p", CaptureTarget.INSPECTION, "i", startedAtDevice = "2026-12-23T12:00:00Z"), room, stored,
    )
}
