package vault.ui.concluded

import vault.local.ReportFailure
import vault.local.reportFailureOf

// A full phone or one without memory is a passing cause that the user can
// solve. Anything else about stored files means they no longer match what
// was generated.
internal fun fileFailureText(cause: Throwable, altered: String): String = when (reportFailureOf(cause)) {
    ReportFailure.NO_SPACE -> AdvancedStrings.noSpace
    ReportFailure.OUT_OF_MEMORY -> AdvancedStrings.noMemory
    else -> altered
}
