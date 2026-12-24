package vault.ui.start

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.KIND_TECHNICAL
import vault.local.PropertyChoice
import vault.ui.start.StartStep.ADDRESS
import vault.ui.start.StartStep.EARLIER_ENTRY
import vault.ui.start.StartStep.EXIT
import vault.ui.start.StartStep.KIND
import vault.ui.start.StartStep.PROPERTY
import vault.ui.start.StartStep.ROOMS

class StartAnswersTest {
    private val house = "prop_1"
    private val typed = AddressForm("Rua das Flores", "120", neighborhood = "Centro", city = " Cuiabá ", state = "MT")

    private fun options(known: Boolean, openEntry: Boolean, properties: Boolean = true) =
        StartOptions(house.takeIf { known }, properties, if (openEntry) setOf(house) else emptySet())

    // Answers every question the plain way: this Property, nothing linked.
    private fun walk(kind: String, options: StartOptions): StartAnswers {
        var answers = StartAnswers(address = typed)
        while (answers.step != ROOMS) {
            answers = when (answers.step) {
                KIND -> answers.chooseKind(kind, options)
                EXIT -> answers.exitWithoutEntry(options)
                PROPERTY -> answers.chooseProperty(house, options)
                ADDRESS -> answers.useTypedAddress()
                EARLIER_ENTRY -> answers.keepSeparate()
                ROOMS -> answers
            }
        }
        return answers
    }

    @Test
    fun everyCombinationAsksOnlyWhatIsMissing() {
        val expected = mapOf(
            Triple(KIND_ENTRY, false, false) to listOf(KIND, PROPERTY, ROOMS),
            Triple(KIND_ENTRY, false, true) to listOf(KIND, PROPERTY, EARLIER_ENTRY, ROOMS),
            Triple(KIND_ENTRY, true, false) to listOf(KIND, ROOMS),
            Triple(KIND_ENTRY, true, true) to listOf(KIND, EARLIER_ENTRY, ROOMS),
            Triple(KIND_EXIT, false, false) to listOf(KIND, EXIT, PROPERTY, ROOMS),
            Triple(KIND_EXIT, false, true) to listOf(KIND, EXIT, PROPERTY, EARLIER_ENTRY, ROOMS),
            Triple(KIND_EXIT, true, false) to listOf(KIND, EXIT, ROOMS),
            Triple(KIND_EXIT, true, true) to listOf(KIND, EXIT, ROOMS),
            Triple(KIND_TECHNICAL, false, false) to listOf(KIND, PROPERTY, ROOMS),
            Triple(KIND_TECHNICAL, false, true) to listOf(KIND, PROPERTY, ROOMS),
            Triple(KIND_TECHNICAL, true, false) to listOf(KIND, ROOMS),
            Triple(KIND_TECHNICAL, true, true) to listOf(KIND, ROOMS),
        )
        expected.forEach { (case, steps) ->
            val (kind, known, openEntry) = case
            assertEquals(steps, walk(kind, options(known, openEntry)).trail, "$case")
        }
    }

    @Test
    fun withoutPropertiesTheFormIsThePropertyQuestion() {
        val none = options(known = false, openEntry = false, properties = false)
        assertEquals(listOf(KIND, ADDRESS, ROOMS), walk(KIND_ENTRY, none).trail)
        assertEquals(listOf(KIND, EXIT, ADDRESS, ROOMS), walk(KIND_EXIT, none).trail)
        assertEquals(listOf(KIND, ADDRESS, ROOMS), walk(KIND_TECHNICAL, none).trail)
    }

    @Test
    fun anAddressAlreadyRegisteredAlsoAsksAboutTheEntry() {
        val options = options(known = false, openEntry = true)
        val form = StartAnswers(address = typed).chooseKind(KIND_ENTRY, options).otherAddress()
        assertEquals(ADDRESS, form.step)
        assertEquals(EARLIER_ENTRY, form.chooseProperty(house, options).step)
        assertEquals(ROOMS, form.useTypedAddress().step)
    }

    @Test
    fun backReturnsToThePreviousQuestionAndKeepsTheAnswers() {
        val options = options(known = false, openEntry = false)
        val rooms = StartAnswers(address = typed).chooseKind(KIND_ENTRY, options).chooseProperty(house, options).addRoom("Sala")
        val property = rooms.back()!!
        assertEquals(PROPERTY, property.step)
        assertEquals(house, property.propertyId)
        assertEquals(listOf("Sala"), property.rooms)
        assertEquals(typed, property.address)
        val kind = property.back()!!
        assertEquals(KIND_ENTRY, kind.kind)
        assertNull(kind.back())
        assertEquals(listOf(KIND, EXIT), kind.chooseKind(KIND_EXIT, options).trail)
    }

    @Test
    fun aSecondTapNeverAnswersTheNextQuestion() {
        val options = options(known = false, openEntry = false)
        val once = StartAnswers().chooseKind(KIND_ENTRY, options)
        assertEquals(once, once.chooseKind(KIND_ENTRY, options))
        val chosen = once.chooseProperty(house, options)
        assertEquals(chosen, chosen.chooseProperty("prop_2", options))
        assertEquals(chosen, chosen.otherAddress())
    }

    @Test
    fun theRequestExistsOnlyAfterTheLastAnswer() {
        val options = options(known = false, openEntry = false)
        val atRooms = StartAnswers(address = typed).chooseKind(KIND_TECHNICAL, options).otherAddress().useTypedAddress()
        assertNull(atRooms.toRequest())
        val request = atRooms.addRoom("Sala").toRequest()!!
        assertEquals(KIND_TECHNICAL, request.kind)
        assertEquals("Centro", assertIs<PropertyChoice.New>(request.property).address.neighborhood)
        assertEquals("Cuiabá" to "MT", request.city to request.state)
        assertNull(atRooms.addRoom("Sala").back()!!.toRequest())
    }

    @Test
    fun aRegisteredPropertyWinsOverAnAbandonedAddress() {
        val options = options(known = true, openEntry = false)
        val request = StartAnswers(address = typed).chooseKind(KIND_ENTRY, options).addRoom("Sala").toRequest()!!
        assertEquals(PropertyChoice.Existing(house), request.property)
        assertEquals("" to "", request.city to request.state)
    }

    @Test
    fun onlyTypedWorkIsWorthAskingBeforeLeaving() {
        val options = options(known = false, openEntry = false)
        assertEquals(false, StartAnswers().chooseKind(KIND_ENTRY, options).hasWork)
        assertTrue(StartAnswers().addRoom("Sala").hasWork)
        assertTrue(StartAnswers(address = AddressForm(street = "Rua")).hasWork)
    }

    @Test
    fun answersSurviveBeingSavedAsText() {
        val answers = walk(KIND_EXIT, options(known = false, openEntry = true)).addRoom("Sala, com varanda").addRoom("Cozinha")
            .copy(address = typed.check(AddressField.CITY).check(AddressField.STREET))
        assertEquals(answers, startAnswersFrom(answers.toSaved()))
        assertEquals(StartAnswers(), startAnswersFrom(StartAnswers().toSaved()))
        assertEquals(StartAnswers(), startAnswersFrom(emptyList()))
    }
}
