package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ReportPrefillTest {
    // Every field that belongs to one job, filled so that a leak is visible.
    private val used = ReportDetails(
        profile = "technical", authorName = "Outro autor", authorTitle = "Arquiteto", authorRole = "Vistoriador",
        propertyMunicipality = "Cuiabá", propertyState = "MT", photoLayout = "detail", participants = "Maria",
        purpose = "p", scope = "s", methods = "m", limitations = "l", analysis = "a", conclusions = "c",
        recommendations = "r", council = "CAU", councilState = "MT", registration = "A1", responsibilityType = "RRT",
        responsibilityReference = "123", standards = "n", authorAcknowledged = true,
        responsibilityDocument = ResponsibilityDocument("rrt_1", "rrt.pdf", 10, "ab".repeat(32)),
        identification = PersonalIdentification(email = "a@b.co"),
        context = ReportContext("C-9", "2026-01-02", "Imobiliária", "resumo", "chaves", "documentos", "referências"),
        professionalReview = ProfessionalReview(true, true, true, "fonte", "2026-01-02"),
    )

    private fun initial(kind: String = "entry", profile: AuthorProfile = AuthorProfile(), sameProperty: ReportDetails? = null,
        entry: ReportDetails? = null, city: String = "", state: String = "") =
        initialReportDetails(kind, profile, sameProperty, entry, city, state)

    @Test
    fun samePropertyGivesOnlyCityAndState() {
        assertEquals(ReportDetails(propertyMunicipality = "Cuiabá", propertyState = "MT"), initial(sameProperty = used))
        assertEquals(ReportDetails(profile = "technical", propertyMunicipality = "Cuiabá", propertyState = "MT"),
            initial("technical", sameProperty = used))
    }

    @Test
    fun linkedExitKeepsTheRentalDataAndNothingElse() {
        assertEquals(ReportDetails(propertyMunicipality = "Cuiabá", propertyState = "MT", participants = "Maria",
            context = ReportContext(contractReference = "C-9", organization = "Imobiliária")), initial("exit", entry = used))
    }

    @Test
    fun cityAndStateComeFromOneSourceOnly() {
        val latest = ReportDetails(propertyMunicipality = "Sinop", propertyState = "MT")
        fun ReportDetails.place() = propertyMunicipality to propertyState
        assertEquals("Santos" to "SP", initial("exit", sameProperty = latest, entry = used, city = " Santos ", state = "SP").place())
        assertEquals("Cuiabá" to "MT", initial("exit", sameProperty = latest, entry = used).place())
        assertEquals("Sinop" to "MT", initial("exit", sameProperty = latest, entry = ReportDetails()).place())
        // A typed city never borrows the state of another one.
        assertEquals("Santos" to "", initial(sameProperty = latest, city = "Santos").place())
    }

    @Test
    fun authorDefaultsFillOnlyWhatIsStillBlank() {
        val profile = AuthorProfile(name = "Ana", company = "Ateliê", methods = "Visual", useInRental = true)
        val exit = initial("exit", profile, entry = used)
        assertEquals(listOf("Ana", "Imobiliária", ""), listOf(exit.authorName, exit.context.organization, exit.methods))
        assertEquals("Visual", initial("technical", profile).methods)
        assertEquals("", initial("entry", profile.copy(useInRental = false)).authorName)
    }

    @Test
    fun aRowExistsOnlyWhenSomethingIsKnown() {
        for (kind in listOf("entry", "exit", "technical")) assertNull(initialDetailsRow("i", kind, initial(kind)))
        val row = assertNotNull(initialDetailsRow("i", "entry", initial(city = "Sinop")))
        assertEquals("Sinop", reportDetailsJson.decodeFromString<ReportDetails>(row.json).propertyMunicipality)
        // What a later save would refuse is refused before any row exists.
        assertFailsWith<IllegalArgumentException> { initialDetailsRow("i", "entry", initial(city = "x".repeat(MAX_REPORT_DETAILS_LENGTH))) }
    }

    @Test
    fun anUnreadableInstantLeavesTheDateBlank() {
        assertEquals("", deviceLocalDate("not-a-date"))
        assertEquals("2026-10-01", deviceLocalDate("2026-10-01T12:00:00Z"))
    }
}
