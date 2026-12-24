package vault.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath

// Author defaults kept on this device only: never part of a Manifest,
// never synchronized. `title` is the profession printed under the name.
@Serializable
data class AuthorProfile(
    val name: String = "",
    val title: String = "",
    val company: String = "",
    val council: String = "",
    val councilState: String = "",
    val registration: String = "",
    val email: String = "",
    val phone: String = "",
    val cpf: String = "",
    val rememberCpf: Boolean = false,
    val useInRental: Boolean = false,
    val methods: String = "",
    val limitations: String = "",
    val references: String = "",
    val standards: String = "",
)

class AuthorProfileStore(
    private val fs: FileSystem,
    private val filesDir: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun file() = "$filesDir/vault/author_profile.json".toPath()
    private fun temporary() = "$filesDir/vault/author_profile.json.tmp".toPath()

    fun load(): AuthorProfile {
        if (!fs.exists(file())) return AuthorProfile()
        return try {
            json.decodeFromString<AuthorProfile>(fs.read(file()) { readUtf8() })
        } catch (_: Exception) {
            AuthorProfile()
        }
    }

    // The CPF reaches the disk only while its own switch is on.
    fun save(profile: AuthorProfile) {
        val stored = if (profile.rememberCpf) profile else profile.copy(cpf = "")
        fs.createDirectories("$filesDir/vault".toPath())
        fs.write(temporary()) { writeUtf8(json.encodeToString(stored)) }
        fs.atomicMove(temporary(), file())
    }

    // An interrupted save can leave personal data in the temporary file.
    fun clear() {
        fs.delete(temporary(), mustExist = false)
        fs.delete(file(), mustExist = false)
    }
}

// Fills blank fields only, once, when an Inspection is created. Everything
// that states something about one specific job stays untouched.
fun ReportDetails.withProfile(profile: AuthorProfile, kind: String): ReportDetails {
    val technical = kind == KIND_TECHNICAL
    if (!technical && !(profile.useInRental && (kind == KIND_ENTRY || kind == KIND_EXIT))) return this
    val identified = copy(
        authorName = authorName.orDefault(profile.name),
        context = context.copy(organization = context.organization.orDefault(profile.company)),
        identification = identification.withContact(profile, technical),
    )
    val filled = if (technical) identified.withProfessionalDefaults(profile) else identified
    // Oversized defaults must not make the new Inspection impossible to save.
    return if (reportDetailsJson.encodeToString(filled).length <= MAX_REPORT_DETAILS_LENGTH) filled else this
}

private fun ReportDetails.withProfessionalDefaults(profile: AuthorProfile): ReportDetails {
    // A council from one registry with a number from another would be a
    // false statement, so the group is copied whole or not at all.
    val takeCouncil = council.isBlank() && councilState.isBlank() && registration.isBlank()
    return copy(
        authorTitle = authorTitle.orDefault(profile.title),
        council = if (takeCouncil) profile.council else council,
        councilState = if (takeCouncil) profile.councilState else councilState,
        registration = if (takeCouncil) profile.registration else registration,
        // The document type follows the council, as the form sets it.
        responsibilityType = if (takeCouncil) responsibilityType.orDefault(responsibilityTypeOf(profile.council)) else responsibilityType,
        methods = methods.orDefault(profile.methods),
        limitations = limitations.orDefault(profile.limitations),
        standards = standards.orDefault(profile.standards),
        context = context.copy(references = context.references.orDefault(profile.references)),
    )
}

// Values the draft would refuse are skipped, never stored half valid. The
// CPF enters technical reports only: it goes in full into the exported ZIP.
private fun PersonalIdentification?.withContact(profile: AuthorProfile, technical: Boolean): PersonalIdentification? {
    val current = this ?: PersonalIdentification()
    val offered = PersonalIdentification(
        cpf = if (technical && profile.rememberCpf) profile.cpf.trim() else "",
        email = profile.email.trim(), phone = profile.phone.trim(),
    )
    val filled = current.copy(
        cpf = if (offered.cpfAccepted()) current.cpf.orDefault(offered.cpf) else current.cpf,
        email = if (offered.emailAccepted()) current.email.orDefault(offered.email) else current.email,
        phone = if (offered.phoneAccepted()) current.phone.orDefault(offered.phone) else current.phone,
    )
    return if (filled == current) this else filled
}

private fun String.orDefault(value: String): String = if (isBlank() && value.isNotBlank()) value.trim() else this

private fun responsibilityTypeOf(council: String): String = when (council) {
    "CREA" -> "ART"
    "CAU" -> "RRT"
    else -> ""
}
