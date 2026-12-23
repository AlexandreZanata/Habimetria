package vault.ui.data

import vault.local.ReportContext
import vault.local.ReportDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportDraftTest {
    @Test
    fun refusedTextStaysOnScreenAndIsNeverStored() {
        val stored = mutableListOf<ReportDetails>()
        val draft = rentalDraft(onChange = stored::add)
        draft.type(ReportInput.CPF, "5299")
        assertEquals("5299", draft.text(ReportInput.CPF))
        assertEquals(emptyList(), stored)

        // The other fields go on being stored.
        draft.type(ReportInput.MUNICIPALITY, "Cuiabá")
        assertEquals("Cuiabá", stored.last().propertyMunicipality)
        assertTrue(stored.none { it.identification?.cpf == "5299" })

        draft.type(ReportInput.CPF, "52998224725")
        assertEquals(emptyMap(), draft.pending)
        assertEquals("529.982.247-25", stored.last().identification?.cpf)
    }

    @Test
    fun correctedFieldNoLongerWaits() {
        val draft = rentalDraft()
        draft.type(ReportInput.EMAIL, "ana@")
        draft.type(ReportInput.CPF, "1")
        assertEquals(setOf(ReportInput.EMAIL, ReportInput.CPF), draft.pending.keys)
        draft.type(ReportInput.EMAIL, "")
        assertEquals(setOf(ReportInput.CPF), draft.pending.keys)
        draft.discardPending()
        assertEquals("", draft.text(ReportInput.CPF))
    }

    @Test
    fun refusedTextSurvivesAsPlainText() {
        val draft = rentalDraft()
        draft.type(ReportInput.CPF, "5299")
        val restored = rentalDraft().apply { restorePending(draft.pendingAsText()) }
        assertEquals("5299", restored.text(ReportInput.CPF))
    }

    @Test
    fun changingADeclaredValueAsksForConfirmationAgain() {
        val draft = technicalDraft()
        draft.type(ReportInput.SCOPE, "Casa e garagem")
        assertEquals(setOf(ReportDeclaration.ATTRIBUTIONS, ReportDeclaration.STANDARDS, ReportDeclaration.AUTHOR), draft.toConfirm)
        assertFalse(draft.value.authorAcknowledged)
        assertTrue(ReportDeclaration.RESPONSIBILITY.read(draft.value))

        draft.declare(ReportDeclaration.STANDARDS, true)
        assertFalse(ReportDeclaration.STANDARDS in draft.toConfirm)
        // Another key typed in the same field does not forget the rest.
        draft.type(ReportInput.SCOPE, "Casa e garagem.")
        assertTrue(ReportDeclaration.AUTHOR in draft.toConfirm)
    }

    @Test
    fun photoSizeAsksNothingAgain() {
        val draft = technicalDraft()
        draft.change { it.copy(photoLayout = "detail") }
        assertEquals(emptySet(), draft.toConfirm)
        assertTrue(draft.value.authorAcknowledged)
    }

    @Test
    fun switchingIdentificationOffKeepsNothingAndOnBringsItBack() {
        val draft = rentalDraft(ReportDetails(authorName = "Ana", authorRole = "Inquilina", identification = contact(email = "ana@casa.com")))
        assertTrue(draft.identified)
        draft.identify(false)
        assertEquals("", draft.value.authorName)
        assertNull(draft.value.identification)
        draft.identify(true)
        assertEquals("Ana", draft.value.authorName)
        assertEquals("ana@casa.com", draft.value.identification?.email)
    }

    @Test
    fun valuesWithoutAPlaceInTheRentalFormAreListed() {
        val draft = rentalDraft(ReportDetails(scope = "Apartamento", council = "CAU", context = ReportContext(keywords = "umidade")))
        assertEquals(listOf(ReportInput.SCOPE, ReportInput.KEYWORDS), draft.leftovers)
        assertTrue(draft.hasLeftoverCouncil)
        // Clearing one does not make its field vanish under the finger.
        draft.type(ReportInput.SCOPE, "")
        assertEquals(2, draft.leftovers.size)
    }

    @Test
    fun problemsAppearAtTheRightMoment() {
        val typing = FieldProblem("x", ProblemTiming.AFTER_TYPING)
        assertNull(visibleProblem(typing, focused = true, asked = true))
        assertEquals("x", visibleProblem(typing, focused = false, asked = false))
        val empty = FieldProblem("x", ProblemTiming.WHEN_ASKED)
        assertNull(visibleProblem(empty, focused = false, asked = false))
        assertEquals("x", visibleProblem(empty, focused = false, asked = true))
        assertEquals("x", visibleProblem(FieldProblem("x", ProblemTiming.NOW), focused = true, asked = false))
        assertNull(visibleProblem(null, focused = false, asked = true))
    }
}
