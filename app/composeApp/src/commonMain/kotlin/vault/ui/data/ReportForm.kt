package vault.ui.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.AuthorProfile
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.ReportDetails
import vault.local.ReportDetailsRepository
import vault.local.ReportField
import vault.local.ResponsibilityDocuments
import vault.local.STATUS_DRAFT
import vault.local.issues
import vault.ui.AppContainer

// Counts used only to write the suggested texts.
internal class ReportFacts(val rooms: List<String>, val photos: Int, val problems: Int)

// One open report form: what is typed, how it is stored and the PDF being
// attached to it.
@Stable
internal class ReportForm(
    container: AppContainer,
    val inspectionId: String,
    kind: String,
    stored: ReportDetails,
    val facts: ReportFacts,
    val profile: AuthorProfile,
) : SavedForm {
    private val session = container.session
    override val save = AutoSave<ReportDetails>(container.scope) { write(it) }
    val draft = ReportDraft(kind, stored, save::changed)
    val attachment = DocumentAttachment(container, this)

    // `Meus dados` is still empty: offer to start it from this report.
    val offersProfile = profile == AuthorProfile()
    var keepsProfile by mutableStateOf(false)
        private set
    private var profileWritten = false

    fun keepProfile(on: Boolean) {
        keepsProfile = on
        save.changed(draft.value)
    }

    private suspend fun write(details: ReportDetails) = withContext(Dispatchers.Default) {
        ReportDetailsRepository(session.db).save(inspectionId, details)
        if (keepsProfile) {
            session.profiles.save(details.toProfile())
            profileWritten = true
        } else if (profileWritten) {
            session.profiles.clear()
            profileWritten = false
        }
    }
}

internal sealed interface ReportOpening {
    // Already SEALED: there is nothing to edit.
    data object Concluded : ReportOpening

    // The stored record cannot be read or belongs to another kind.
    data object Unreadable : ReportOpening
    data class Editing(val form: ReportForm) : ReportOpening
}

internal suspend fun openReport(container: AppContainer, inspectionId: String): ReportOpening {
    val session = container.session
    val inspection = session.repository.getInspection(inspectionId) ?: throw LocalValidationException("inspection not found")
    if (inspection.status != STATUS_DRAFT) return ReportOpening.Concluded
    dropOutdatedReport(inspectionId, inspection.kind)
    openReports.current(inspectionId)?.let { return ReportOpening.Editing(it) }
    val details = readDetails(session, inspectionId, inspection.kind) ?: return ReportOpening.Unreadable
    val journey = session.journey.snapshot(inspectionId)
    val facts = ReportFacts(
        rooms = journey?.rooms.orEmpty().map { it.room.label },
        photos = journey?.photoCount ?: 0,
        problems = journey?.findingCount ?: 0,
    )
    val profile = session.profiles.load()
    val damaged = session.documentDamaged(details)
    return ReportOpening.Editing(
        openReports.open(inspectionId) {
            ReportForm(container, inspectionId, inspection.kind, details, facts, profile).also { it.draft.documentDamaged = damaged }
        },
    )
}

// The kind can change in step 1 while a form is open. That change already
// carried the stored text over, and writing the old form would undo it.
private fun dropOutdatedReport(inspectionId: String, kind: String) {
    val form = openReports.current(inspectionId)?.takeIf { it.draft.kind != kind } ?: return
    form.save.discard()
    openReports.forget(inspectionId)
}

// For the screens after the form: true when everything typed is stored.
// A form with refused text is left for its own screen to report.
internal suspend fun settleReport(inspectionId: String, kind: String): Boolean {
    dropOutdatedReport(inspectionId, kind)
    val stored = openReports.settle(inspectionId)
    if (stored && openReports.current(inspectionId)?.draft?.pending?.isEmpty() == true) openReports.forget(inspectionId)
    return stored
}

private suspend fun readDetails(session: LocalSession, inspectionId: String, kind: String): ReportDetails? =
    try {
        ReportDetailsRepository(session.db).get(inspectionId)
            .takeIf { details -> details.issues(kind).none { it.field == ReportField.PROFILE } }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

// Reads and checks the attached file: call it off the main thread.
internal fun LocalSession.documentDamaged(details: ReportDetails): Boolean {
    val document = details.responsibilityDocument ?: return false
    return runCatching { ResponsibilityDocuments(filesDir).verified(document) }.isFailure
}

// First content of `Meus dados`. The CPF is left out: it has its own switch.
internal fun ReportDetails.toProfile(): AuthorProfile {
    val technical = profile == "technical"
    return AuthorProfile(
        name = authorName.trim(),
        title = authorTitle.trim(),
        company = context.organization.trim(),
        council = if (technical) council else "",
        councilState = if (technical) councilState else "",
        registration = if (technical) registration.trim() else "",
        email = identification?.email.orEmpty().trim(),
        phone = identification?.phone.orEmpty().trim(),
        // Asked from a rental, so it has to reach the next one.
        useInRental = !technical,
    )
}
