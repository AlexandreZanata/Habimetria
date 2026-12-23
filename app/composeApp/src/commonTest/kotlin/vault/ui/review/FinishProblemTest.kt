package vault.ui.review

import vault.local.FinishState
import vault.local.ReportDetails
import vault.local.ReportFailure
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind
import vault.local.SEAL_REPORT_DETAILS
import vault.local.SEAL_UNREADABLE
import vault.local.SealEligibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FinishProblemTest {
    private val issue = ReportIssue(ReportField.SCOPE, ReportIssueKind.MISSING)

    private fun blocked(vararg reasons: String, issues: List<ReportIssue> = emptyList()) = FinishState.Blocked(
        reasons.toList(),
        SealEligibility("insp", 1, 1, 0, emptyList(), emptyList(), false, false, reasons.toList(), reportIssues = issues),
    )

    @Test
    fun solvedReasonsLeaveTheScreen() {
        val state = blocked("$SEAL_UNREADABLE:2", SEAL_REPORT_DETAILS, issues = listOf(issue))
        val all = finishProblem(ReviewFacts(photos = 5, finish = state, issues = listOf(issue), damagedPhotos = 2))
        assertEquals("${ReviewStrings.blockedByPhotos}\n${ReviewStrings.blockedByData}", all)
        assertEquals(ReviewStrings.blockedByData, finishProblem(ReviewFacts(photos = 5, finish = state, issues = listOf(issue))))
        assertNull(finishProblem(ReviewFacts(photos = 5, finish = state)))
    }

    @Test
    fun refusalWithoutANamedFieldIsStillExplained() {
        assertEquals(ReviewStrings.blockedByUnknownData, finishProblem(ReviewFacts(photos = 5, finish = blocked(SEAL_REPORT_DETAILS))))
        assertNotNull(finishProblem(ReviewFacts(photos = 5, finish = blocked("something-new"))))
    }

    @Test
    fun everyFailureSaysThatNothingWasLost() {
        ReportFailure.entries.forEach { reason ->
            val text = finishProblem(ReviewFacts(photos = 5, finish = FinishState.Failed(reason, concluded = false)))
            assertTrue(text.orEmpty().endsWith(ReviewStrings.nothingLost), reason.name)
        }
        assertNull(finishProblem(ReviewFacts(photos = 5, finish = FinishState.Failed(ReportFailure.OTHER, concluded = true))))
    }

    @Test
    fun addressIsShownAsItIsPrinted() {
        val details = ReportDetails(propertyMunicipality = "Cuiabá", propertyState = "MT")
        assertEquals("Rua das Flores, 120\nCuiabá / MT", printedAddress("Rua das Flores, 120", details))
        assertEquals("Rua das Flores, 120", printedAddress("Rua das Flores, 120", ReportDetails()))
    }
}
