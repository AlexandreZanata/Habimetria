package vault.ui.account

import vault.account.GoogleAnswer
import vault.ui.settings.AboutStrings
import vault.ui.settings.HelpStrings
import vault.ui.settings.PrivacyStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// What the app says about the account must be true in each combination of
// the account and the Drive, and must never promise to keep an Inspection.
class AccountWordsTest {
    private val pages = AccountPages(SERVICE)
    private val codes = listOf(
        "network_unavailable", "service_unavailable", "too_many_attempts", "authentication_required", "email_in_use", "session_limit",
        "hosted_data", "deletion_unknown", "origin_mismatch", "session_changed", "storage_locked", "storage_unavailable",
        "invalid_response", "not_found", "sign_in_required",
    )
    private val answers = listOf(
        GoogleAnswer.Closed, GoogleAnswer.NoAccount, GoogleAnswer.OutdatedServices, GoogleAnswer.Interrupted, GoogleAnswer.Unavailable,
    )

    private fun help(withDrive: Boolean, withAccount: Boolean) = HelpStrings.sections(withDrive, withAccount).flatMap { it.topics }

    private val accountTexts = codes.flatMap { listOf(entryNews(it, pages).text, sessionNews(it, pages).text) } +
        answers.mapNotNull { googleNews(it)?.text } +
        ENDED_CODES.mapNotNull { endedNews(it, pages)?.text } +
        AccountWork.entries.map(AccountStrings::working) +
        help(withDrive = true, withAccount = true).last().let { listOf(it.question, it.answer) } +
        listOf(
            AccountStrings.row(saved = false, AccountPhase.Out), AccountStrings.row(saved = true, AccountPhase.Out),
            AccountStrings.endAccessBody("Samsung"), AccountStrings.signedOut, AccountStrings.signedOutHereOnly, AccountStrings.forgetBody,
            EntryStrings.onlyIdentifies, EntryStrings.whatFor, EntryStrings.whatIsStored, EntryStrings.optional, EntryStrings.notDrive,
            EntryStrings.noGoogleServices, EntryStrings.endedBody, EntryStrings.deletionPageBody,
            DeletionStrings.erased, DeletionStrings.stays, DeletionStrings.notTouched, DeletionStrings.done, DeletionStrings.notDone,
            DeletionStrings.unknown, DeletionStrings.unknownBody, DeletionStrings.ifCheckFails, DeletionStrings.serverNotTold,
            DeletionStrings.eraseKeepsAccount(pages.deletion), DeletionStrings.eraseForgetsRequest(pages.deletion), PrivacyStrings.accountBody, PrivacyStrings.eraseAccount,
        )

    @Test
    fun theAccountIsNeverCalledACopyOfAnything() {
        val forbidden = Regex("backup|sincroni|nuvem|cópias? de segurança|recupera", RegexOption.IGNORE_CASE)
        accountTexts.forEach { assertFalse(forbidden.containsMatchIn(it), it) }
    }

    // Two connections with Google live side by side: neither may be taken
    // for the other.
    @Test
    fun theDriveIsWrittenInFull() {
        accountTexts.forEach { assertFalse(Regex("(?<!Google )Drive").containsMatchIn(it), it) }
        val privacy = PrivacyStrings.localOnly(withDrive = true, withAccount = true)
        assertTrue("Conta do Habimetria" in privacy && "Google Drive" in privacy)
        assertTrue("Conta do Google" in PrivacyStrings.driveBody)
    }

    @Test
    fun beforeEnteringThePersonKnowsWhatItIs() {
        assertEquals("Hoje a conta só identifica você. Ela não guarda as suas vistorias.", EntryStrings.onlyIdentifies)
        listOf("nome", "e-mail", "Conta do Google", "modelo do celular", "endereço IP").forEach {
            assertTrue(it in EntryStrings.whatIsStored, it)
        }
        assertTrue("maiores de 18 anos" in EntryStrings.optional)
    }

    // Another phone, the operator or 24 months without use may have deleted
    // it: only the renewal of a deletion asked here says that it exists.
    @Test
    fun nothingPromisesThatTheAccountStillExists() {
        accountTexts.forEach { assertFalse("continua existindo" in it, it) }
        assertTrue("não exclui a conta" in EntryStrings.endedBody && "cria uma conta nova" in EntryStrings.endedBody)
        assertTrue("não foi excluída" in endedNews("account_not_deleted", pages)!!.text)
        assertTrue("Não deu para confirmar" in endedNews("deletion_unprovable", pages)!!.text)
        assertNull(endedNews("sign_in_required", pages))
    }

    // Trying again only helps when the cause is known.
    @Test
    fun whatGoogleRefusedHasACause() {
        listOf(GoogleAnswer.Interrupted, GoogleAnswer.Unavailable).forEach { assertTrue("internet" in googleNews(it)!!.text) }
        val none = googleNews(GoogleAnswer.NoAccount)!!.text
        assertTrue("não ofereceu" in none && "Google Play Services" in none)
    }

    // Half of a dialog at 360 dp holds about this much on one line.
    @Test
    fun theButtonsOfTheDialogsFitSideBySide() {
        listOf(AccountStrings.endAccess, AccountStrings.forgetConfirm, DeletionStrings.delete).forEach { assertTrue(it.length <= 15, it) }
    }

    // The periods of docs/03-architecture/account_deletion.md.
    @Test
    fun theQuestionSaysWhatIsErasedAndWhatStays() {
        listOf("nome", "e-mail", "Conta do Google", "celulares").forEach { assertTrue(it in DeletionStrings.erased, it) }
        assertTrue("6 meses" in DeletionStrings.stays && "30 dias" in DeletionStrings.stays && "enquanto o serviço existir" in DeletionStrings.stays)
        assertTrue("cópias internas do servidor ainda podem ter o seu nome e o seu e-mail" in DeletionStrings.stays)
        assertTrue("vistorias deste celular" in DeletionStrings.notTouched && "Google Drive" in DeletionStrings.notTouched)
    }

    @Test
    fun withoutTheAccountNothingMentionsIt() {
        listOf(true, false).forEach { withDrive ->
            val texts = listOf(PrivacyStrings.title(false), PrivacyStrings.localOnly(withDrive, false), AboutStrings.trademark(withDrive, false).orEmpty()) +
                AboutStrings.does(withDrive, false) + help(withDrive, false).flatMap { listOf(it.question, it.answer) }
            texts.forEach { assertFalse("Conta do Habimetria" in it || "conta opcional" in it, it) }
        }
        assertNull(AboutStrings.trademark(withDrive = false, withAccount = false))
    }

    @Test
    fun withTheAccountEachPromiseStillHolds() {
        listOf(true, false).forEach { withDrive ->
            val privacy = PrivacyStrings.localOnly(withDrive, withAccount = true)
            assertTrue("sem internet e sem conta" in privacy && "Conta do Habimetria, que é opcional" in privacy, privacy)
            assertEquals(withDrive, "Google Drive" in privacy)
            // The name and the e-mail do reach Habimetria.
            listOf("não tem conta", "não usa a internet", "dados pessoais").forEach { assertFalse(it in privacy, it) }
            assertFalse("Seus dados" in PrivacyStrings.title(withAccount = true))
            assertTrue(PrivacyStrings.shared(withDrive, withAccount = true).startsWith("Das suas vistorias, só os arquivos que você compartilhar"))
            assertTrue(AboutStrings.does(withDrive, true).containsAll(AboutStrings.does(withDrive, false)))
            assertEquals(help(withDrive, false).size + 1, help(withDrive, true).size)
            val changing = help(withDrive, true).single { "trocar de celular" in it.question }.answer
            assertTrue("no celular novo não traz as vistorias" in changing, changing)
            assertEquals(withDrive, "Google Drive" in help(withDrive, true).last().answer)
        }
    }

    // The app has no other way to reach a person without a session.
    @Test
    fun theAddressesComeFromTheOrigin() {
        assertEquals("$SERVICE/termos/" to "$SERVICE/privacidade/", pages.terms to pages.policy)
        assertEquals("$SERVICE/excluir-conta/", pages.deletion)
        listOf(entryNews("email_in_use", pages), sessionNews("hosted_data", pages)).forEach { assertTrue(it.text.endsWith(pages.deletion)) }
    }
}
