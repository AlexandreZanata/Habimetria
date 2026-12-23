package vault.ui.data

import vault.local.AuthorProfile
import vault.local.KIND_ENTRY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileFormTest {
    private val stored = mutableListOf<AuthorProfile>()
    private val draft = FormDraft(AuthorProfile(), ProfileInput.entries, ::profileAccepts, stored::add)

    @Test
    fun halfACpfIsKeptOnScreenOnly() {
        draft.type(ProfileInput.CPF, "5299")
        draft.type(ProfileInput.NAME, "Ana Souza")
        assertEquals("5299", draft.text(ProfileInput.CPF))
        assertEquals("", stored.last().cpf)
        assertEquals("Ana Souza", stored.last().name)
    }

    @Test
    fun phoneIsStoredAsItIsPrinted() {
        draft.type(ProfileInput.PHONE, "65993221100")
        assertEquals("(65) 99322-1100", stored.last().phone)
    }

    @Test
    fun firstProfileComesFromTheReportWithoutTheCpf() {
        val report = completeTechnical.copy(identification = contact(cpf = "529.982.247-25", email = "ana@casa.com"))
        val profile = report.toProfile()
        assertEquals("CAU", profile.council)
        assertEquals("ana@casa.com", profile.email)
        assertEquals("", profile.cpf)
        assertFalse(profile.useInRental)
    }

    @Test
    fun fillingFromTheProfileIsOfferedOnlyWhenItChangesSomething() {
        val profile = AuthorProfile(name = "Ana Souza", useInRental = true)
        assertTrue(rentalDraft().canFillFrom(profile))
        assertFalse(rentalDraft().canFillFrom(AuthorProfile()))
        val filled = ReportDraft(KIND_ENTRY, rental) {}.apply { fillFrom(profile) }
        assertTrue(filled.identified)
        assertFalse(filled.canFillFrom(profile))
    }
}
