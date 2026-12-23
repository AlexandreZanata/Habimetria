package vault.ui.review

import vault.local.FinishState
import vault.local.ReportFailure
import vault.local.SEAL_EMPTY
import vault.local.SEAL_PACKAGE_SIZE
import vault.local.SEAL_REPORT_DETAILS
import vault.local.SEAL_TOO_MANY_PHOTOS
import vault.local.SEAL_UNREADABLE
import vault.local.SEAL_WITHOUT_ROOM

// Why finishing stopped, in sentences. Null when nothing is wrong or when
// every reason has been solved since then.
internal fun finishProblem(facts: ReviewFacts): String? = when (val state = facts.finish) {
    is FinishState.Failed -> if (state.concluded) null else ReviewStrings.failure(state.reason)
    is FinishState.Blocked -> state.reasons.mapNotNull { blockedText(it, state, facts) }.distinct()
        .takeIf { it.isNotEmpty() }?.joinToString("\n")
    else -> null
}

private fun blockedText(reason: String, state: FinishState.Blocked, facts: ReviewFacts): String? =
    when (reason.substringBefore(':')) {
        SEAL_EMPTY -> ReviewStrings.noPhotos.takeIf { facts.photos == 0 }
        // Without a named field the reason stays until finishing is tried again.
        SEAL_REPORT_DETAILS -> when {
            facts.issues.isNotEmpty() -> ReviewStrings.blockedByData
            state.eligibility?.reportIssues.isNullOrEmpty() -> ReviewStrings.blockedByUnknownData
            else -> null
        }
        SEAL_UNREADABLE, SEAL_WITHOUT_ROOM -> ReviewStrings.blockedByPhotos.takeIf { facts.damagedPhotos > 0 }
        SEAL_TOO_MANY_PHOTOS -> ReviewStrings.tooManyPhotos.takeIf { reason in facts.limits }
        SEAL_PACKAGE_SIZE -> ReviewStrings.tooLarge.takeIf { reason in facts.limits }
        else -> ReviewStrings.failure(ReportFailure.OTHER)
    }
