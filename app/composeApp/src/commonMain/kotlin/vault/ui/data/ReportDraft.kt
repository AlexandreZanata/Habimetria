package vault.ui.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import vault.local.AuthorProfile
import vault.local.KIND_TECHNICAL
import vault.local.PersonalIdentification
import vault.local.ReportDetails
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind
import vault.local.ResponsibilityDocument
import vault.local.clearStaleAcknowledgements
import vault.local.clearedAcknowledgements
import vault.local.issues
import vault.local.withProfile

// Report data of one DRAFT while it is edited, with the rules that go
// beyond a single field: declarations follow what they declare, and what a
// switch hides comes back when it is turned on again.
@Stable
internal class ReportDraft(
    val kind: String,
    stored: ReportDetails,
    onChange: (ReportDetails) -> Unit,
) : FormDraft<ReportDetails, ReportInput>(stored, ReportInput.entries, { accepted(it, kind) }, onChange) {
    val technical = kind == KIND_TECHNICAL

    // Values the form of this kind has no place for, kept from another
    // kind or an older version. Listed once, so clearing one while typing
    // does not make its field disappear.
    val leftovers: List<ReportInput> =
        ReportInput.entries.filter { it !in formInputs(technical) && it.read(stored).isNotBlank() }
    val hasLeftoverDocument = !technical && stored.responsibilityDocument != null
    val hasLeftoverCouncil = !technical && stored.council.isNotBlank()

    var identified by mutableStateOf(stored.isIdentified())
        private set
    var consulted by mutableStateOf(stored.hasConsultation())
        private set

    // Declarations that a change of data undid and nobody confirmed again.
    var toConfirm by mutableStateOf(emptySet<ReportDeclaration>())
        private set

    // The file behind the attached document is gone from this device.
    var documentDamaged by mutableStateOf(false)

    val issues: List<ReportIssue> by derivedStateOf {
        val lost = ReportIssue(ReportField.RESPONSIBILITY_DOCUMENT, ReportIssueKind.INVALID)
        val found = value.issues(kind)
        if (documentDamaged && value.responsibilityDocument != null) (found + lost).distinct().sortedBy { it.field } else found
    }

    // What still needs the user, in form order, by key.
    val openKeys: List<String> by derivedStateOf {
        (issues.map { it.field.name } + pending.keys.map { it.key }).distinct().sortedBy(::formOrder)
    }

    private var hiddenIdentity = stored
    private var hiddenConsultation = stored

    fun openIn(section: ReportSection): Int = openKeys.count { ReportSection.of(it) == section }

    fun declare(declaration: ReportDeclaration, on: Boolean) {
        change { declaration.write(it, on) }
    }

    fun attach(document: ResponsibilityDocument) {
        documentDamaged = false
        store(value.copy(responsibilityDocument = document))
    }

    fun canFillFrom(profile: AuthorProfile): Boolean = value.withProfile(profile, kind) != value

    fun fillFrom(profile: AuthorProfile) {
        change { it.withProfile(profile, kind) }
        identified = identified || value.isIdentified()
    }

    fun identify(on: Boolean) {
        identified = on
        if (on) {
            change { it.withIdentityOf(hiddenIdentity) }
        } else {
            hiddenIdentity = value
            discardPending(RentalFields.identity)
            change { it.withIdentityOf(ReportDetails()).copy(identification = null, authorAcknowledged = false) }
            toConfirm = toConfirm - ReportDeclaration.AUTHOR
        }
    }

    fun consult(on: Boolean) {
        consulted = on
        if (!on) hiddenConsultation = value
        val source = if (on) hiddenConsultation else ReportDetails()
        discardPending(CONSULTATION)
        change { details -> CONSULTATION.fold(details) { result, input -> input.write(result, input.read(source)) } }
    }

    override fun settled(before: ReportDetails, after: ReportDetails): ReportDetails {
        val cleared = clearedAcknowledgements(before, after)
        val clean = clearStaleAcknowledgements(before, after)
        toConfirm = ReportDeclaration.entries
            .filter { (it in toConfirm || it.field in cleared) && !it.read(clean) }.toSet()
        return clean
    }
}

// ReportField lists the form in reading order; optional fields come last.
internal fun formOrder(key: String): Int =
    ReportField.entries.firstOrNull { it.name == key }?.ordinal ?: ReportField.entries.size

private val CONSULTATION = listOf(ReportInput.CONSULTATION_SOURCE, ReportInput.CONSULTATION_DATE)

private fun accepted(details: ReportDetails, kind: String): Boolean =
    try {
        details.validate(kind, forSeal = false)
        true
    } catch (_: IllegalArgumentException) {
        false
    }

private fun ReportDetails.isIdentified(): Boolean =
    identification != null || RentalFields.identity.any { it.read(this).isNotBlank() }

private fun ReportDetails.hasConsultation(): Boolean = CONSULTATION.any { it.read(this).isNotBlank() }

private fun ReportDetails.withIdentityOf(other: ReportDetails): ReportDetails = copy(
    authorName = other.authorName,
    authorRole = other.authorRole,
    authorTitle = other.authorTitle,
    context = context.copy(organization = other.context.organization),
    identification = other.identification ?: PersonalIdentification(),
)
