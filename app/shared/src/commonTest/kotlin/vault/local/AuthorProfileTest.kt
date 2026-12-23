package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.*

class AuthorProfileTest {
    private val fs = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("profile")).toString()
    private val file = "$directory/vault/author_profile.json".toPath()
    private val profile = AuthorProfile(
        name = "Ana Souza", title = "Arquiteta", company = "Souza Vistorias", council = "CAU", councilState = "MT",
        registration = "A1", email = "ana@example.com", phone = "65 90000-0000", cpf = "529.982.247-25", rememberCpf = true,
        methods = "Inspeção visual", limitations = "Sem ensaios", references = "Referência", standards = "Norma",
    )
    private val blank = ReportDetails(profile = "technical")

    @AfterTest fun cleanUp() = fs.deleteRecursively(directory.toPath())

    @Test fun savedProfileIsReadByANewStoreAndRemovedOnRequest() {
        AuthorProfileStore(fs, directory).save(profile)
        assertEquals(profile, AuthorProfileStore(fs, directory).load())

        val temporary = "$directory/vault/author_profile.json.tmp".toPath()
        fs.write(temporary) { writeUtf8("interrupted save with a CPF") }
        AuthorProfileStore(fs, directory).clear()
        assertFalse(fs.exists(file) || fs.exists(temporary))
        assertEquals(AuthorProfile(), AuthorProfileStore(fs, directory).load())
    }

    @Test fun cpfReachesTheDiskOnlyWithItsSwitch() {
        val store = AuthorProfileStore(fs, directory)
        store.save(profile.copy(rememberCpf = false))
        assertFalse(fs.read(file) { readUtf8() }.contains("529"))
        assertEquals("", store.load().cpf)
        assertEquals("Ana Souza", store.load().name)
    }

    @Test fun damagedFileFallsBackToDefaultsAndCanBeReplaced() {
        fs.createDirectories(file.parent!!)
        fs.write(file) { writeUtf8("{\"name\":\"An") }
        val store = AuthorProfileStore(fs, directory)
        assertEquals(AuthorProfile(), store.load())
        store.save(profile)
        assertEquals(profile, store.load())
    }

    @Test fun technicalReportsTakeEveryDefaultButNoStatementAboutTheJob() {
        val filled = blank.withProfile(profile, "technical")
        assertEquals(
            blank.copy(authorName = "Ana Souza", authorTitle = "Arquiteta", council = "CAU", councilState = "MT",
                registration = "A1", responsibilityType = "RRT", methods = "Inspeção visual", limitations = "Sem ensaios",
                standards = "Norma", context = ReportContext(organization = "Souza Vistorias", references = "Referência"),
                identification = PersonalIdentification("529.982.247-25", "ana@example.com", "65 90000-0000")),
            filled,
        )
        // The council is accepted, and what belongs to the job is still asked.
        val missing = filled.issues("technical").map { it.field }
        assertFalse(ReportField.COUNCIL in missing)
        assertTrue(missing.containsAll(listOf(ReportField.PURPOSE, ReportField.RESPONSIBILITY_REFERENCE,
            ReportField.RESPONSIBILITY_ACK, ReportField.ATTRIBUTIONS_ACK, ReportField.STANDARDS_ACK, ReportField.AUTHOR_ACK)))
    }

    @Test fun typedValuesWinAndTheCouncilGroupIsNeverMixed() {
        val typed = blank.copy(authorName = "Outra pessoa", registration = "B2",
            identification = PersonalIdentification(email = "outra@example.com"))
        val filled = typed.withProfile(profile, "technical")
        assertEquals("Outra pessoa", filled.authorName)
        assertEquals(listOf("", "", "B2", ""),
            listOf(filled.council, filled.councilState, filled.registration, filled.responsibilityType))
        assertEquals("outra@example.com", filled.identification?.email)
        assertEquals("65 90000-0000", filled.identification?.phone)
    }

    @Test fun rentalReportsTakeOnlyIdentityAndOnlyWhenAsked() {
        val rental = ReportDetails()
        listOf("entry", "exit").forEach { kind ->
            assertEquals(rental, rental.withProfile(profile, kind))
            assertEquals(
                rental.copy(authorName = "Ana Souza", context = ReportContext(organization = "Souza Vistorias"),
                    identification = PersonalIdentification(email = "ana@example.com", phone = "65 90000-0000")),
                rental.withProfile(profile.copy(useInRental = true), kind),
            )
        }
    }

    @Test fun badDefaultsNeverMakeADraftImpossibleToSave() {
        val invalid = profile.copy(email = "ana@", phone = "9".repeat(41), cpf = "111")
        val filled = blank.withProfile(invalid, "technical")
        assertNull(filled.identification)
        filled.validate("technical", forSeal = false)

        val oversized = profile.copy(methods = "x".repeat(MAX_REPORT_DETAILS_LENGTH))
        assertEquals(blank, blank.withProfile(oversized, "technical"))
        assertEquals(blank, blank.withProfile(AuthorProfile(), "technical"))
    }
}
