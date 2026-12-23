package vault.ui.start

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import vault.local.MAX_ROOM_LABEL
import vault.local.defaultRoomSuggestions

class RoomMarkingTest {
    private fun rooms(vararg labels: String) = labels.fold(StartAnswers()) { answers, label -> answers.addRoom(label) }

    @Test
    fun nothingIsAddedBeforeTheFirstTap() {
        assertEquals(emptyList(), StartAnswers().rooms)
        assertEquals(defaultRoomSuggestions, roomOffers(defaultRoomSuggestions, emptyList()))
    }

    @Test
    fun addingOneOffersTheNextNumberInTheSamePlace() {
        val offers = roomOffers(listOf("Sala", "Quarto 1", "Banheiro"), rooms("Quarto 1", "Banheiro").rooms)
        assertEquals(listOf("Sala", "Quarto 2", "Banheiro 2"), offers)
    }

    @Test
    fun aRemovedNumberIsOfferedAgainAndTheOthersKeepTheirNames() {
        val left = rooms("Quarto 1", "Quarto 2", "Quarto 3").removeRoom("Quarto 2")
        assertEquals(listOf("Quarto 1", "Quarto 3"), left.rooms)
        assertEquals(listOf("Quarto 2"), roomOffers(listOf("Quarto 1"), left.rooms))
    }

    @Test
    fun theUsersOwnNumberedListIsNotOfferedTwice() {
        assertEquals(listOf("Quarto 2", "Quarto 3"), roomOffers(listOf("Quarto 1", "Quarto 2", "Quarto 3"), listOf("Quarto 1")))
    }

    @Test
    fun theSameTapTwiceAddsOneRoom() {
        assertEquals(listOf("Sala"), rooms("Sala", "Sala", " sala ").rooms)
        assertEquals(emptyList(), rooms("  ").rooms)
    }

    @Test
    fun renamingKeepsThePositionAndRefusesANameInUse() {
        val answers = rooms("Sala", "Quarto 1", "Cozinha")
        assertEquals(listOf("Sala", "Suíte", "Cozinha"), answers.renameRoom("Quarto 1", " Suíte ").rooms)
        assertEquals(answers, answers.renameRoom("Quarto 1", "sala"))
        assertEquals(listOf("SALA", "Quarto 1", "Cozinha"), answers.renameRoom("Sala", "SALA").rooms)
    }

    @Test
    fun aNameInUseComesWithAFreeOne() {
        val taken = assertIs<RoomNameProblem.Taken>(roomNameProblem("area de servico", listOf("Área de serviço")))
        assertEquals("area de servico 2", taken.free)
        assertEquals(RoomNameProblem.Empty, roomNameProblem("  ", emptyList()))
        assertEquals(RoomNameProblem.TooLong, roomNameProblem("a".repeat(MAX_ROOM_LABEL + 1), emptyList()))
        assertNull(roomNameProblem("Sala", namesExcept("Sala", listOf("Sala", "Cozinha"))))
    }

    @Test
    fun onlyOneOfTwoEqualNamesIsLeftOut() {
        assertEquals(listOf("Sala"), namesExcept("Sala", listOf("Sala", "Sala")))
        assertEquals(listOf("Sala"), namesExcept("Quarto", listOf("Sala")))
    }
}
