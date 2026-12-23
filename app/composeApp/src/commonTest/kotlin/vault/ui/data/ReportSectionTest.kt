package vault.ui.data

import vault.local.ReportDetails
import vault.local.ReportField
import vault.local.issues
import vault.local.KIND_TECHNICAL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportSectionTest {
    @Test
    fun everyFieldThatCanBeMissingHasOneSection() {
        val whole = setOf(ReportField.PROFILE, ReportField.TOTAL_LENGTH)
        ReportField.entries.forEach { field ->
            val owners = ReportSection.entries.filter { field.name in it.keys }
            if (field in whole) assertEquals(emptyList(), owners, field.name) else assertEquals(1, owners.size, field.name)
        }
        whole.forEach { assertNull(ReportSection.of(it.name)) }
    }

    @Test
    fun everyValueOfTheReportHasAPlaceInOneOfTheForms() {
        ReportInput.entries.forEach { assertTrue(it in formInputs(true) || it in formInputs(false), it.name) }
        assertEquals(ReportInput.entries.size, ReportInput.entries.map { it.key }.toSet().size)
    }

    @Test
    fun completeReportLeavesNothingOpen() {
        val draft = technicalDraft()
        assertEquals(emptyList(), completeTechnical.issues(KIND_TECHNICAL))
        ReportSection.entries.forEach { assertEquals(0, draft.openIn(it), it.name) }
        assertEquals(emptyList(), initiallyOpen(draft, field = null))
    }

    @Test
    fun openItemsAreCountedInTheirSection() {
        val draft = technicalDraft(completeTechnical.copy(council = "", registration = "", scope = ""))
        assertEquals(2, draft.openIn(ReportSection.AUTHOR))
        assertEquals(1, draft.openIn(ReportSection.SCOPE_AND_METHOD))
        assertEquals(0, draft.openIn(ReportSection.SERVICE))
        assertEquals(draft.openKeys.size, ReportSection.entries.sumOf(draft::openIn))
    }

    @Test
    fun refusedTextKeepsAnOptionalFieldOpen() {
        val draft = technicalDraft()
        draft.type(ReportInput.CPF, "5299")
        assertEquals(1, draft.openIn(ReportSection.AUTHOR))
        assertEquals(listOf(ReportInput.CPF.key), draft.openKeys)
    }

    @Test
    fun formOpensTheSectionOfTheFieldAskedFor() {
        assertEquals(listOf(ReportSection.SOURCES.name), initiallyOpen(technicalDraft(), ReportField.REFERENCES.name))
        assertEquals(emptyList(), initiallyOpen(rentalDraft(), ReportField.INSPECTION_DATE.name))
        assertEquals(1, initiallyOpen(rentalDraft(), ReportField.CPF.name).size)
    }

    @Test
    fun nextOpenItemFollowsTheFormAndStartsOver() {
        val open = listOf("PURPOSE", "REGISTRATION", "SCOPE")
        assertEquals("PURPOSE", nextOpenKey(open, last = null))
        assertEquals("REGISTRATION", nextOpenKey(open, last = "PURPOSE"))
        // Solved meanwhile, so it is no longer in the list.
        assertEquals("SCOPE", nextOpenKey(open, last = "RESPONSIBILITY_REFERENCE"))
        assertEquals("PURPOSE", nextOpenKey(open, last = "SCOPE"))
        assertNull(nextOpenKey(emptyList(), last = "SCOPE"))
    }

    @Test
    fun everyIssueHasANameAndAnInstruction() {
        val issues = ReportDetails(profile = "technical").issues(KIND_TECHNICAL)
        assertTrue(issues.size > 10)
        issues.forEach {
            assertTrue(ReportLabels.name(it.field, true, ReportDetails()).isNotBlank())
            assertNotNull(reportIssueText(it).takeIf { text -> text.endsWith(".") }, it.field.name)
        }
    }
}
