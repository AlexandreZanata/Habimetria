package vault.ui.concluded

import vault.local.ReportFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FailureAdviceTest {
    @Test
    fun aButtonAppearsOnlyWhenTryingAgainCanHelp() {
        val expected = mapOf(
            ReportFailure.SIGNING_KEY_LOST to NextTry.NONE,
            ReportFailure.PHOTO_MISSING to NextTry.NONE,
            ReportFailure.REPORT_ALTERED to NextTry.NEW_VERSION,
            ReportFailure.NO_SPACE to NextTry.SAME,
            ReportFailure.OUT_OF_MEMORY to NextTry.SAME,
            ReportFailure.CANCELLED to NextTry.SAME,
            ReportFailure.OTHER to NextTry.SAME,
        )
        assertEquals(expected, ReportFailure.entries.associateWith { failureAdvice(it).next })
    }

    @Test
    fun everyReasonHasItsOwnWordsAndSaysWhatIsSafe() {
        val texts = ReportFailure.entries.map { failureAdvice(it).text }
        assertEquals(texts.size, texts.toSet().size)
        texts.forEach { text ->
            assertTrue(listOf("salv", "continua").any { it in text }, text)
            listOf("laudo", "manifesto", "lacrad", "pacote", " erro").forEach { assertTrue(it !in text.lowercase(), text) }
        }
    }

    @Test
    fun certificateFailuresAreExplained() {
        assertTrue("senha" in declarationFailureText(IllegalArgumentException("A1 file or password invalid")))
        assertTrue("validade" in declarationFailureText(IllegalArgumentException("certificate outside device validity period")))
        assertTrue("chave" in declarationFailureText(IllegalArgumentException("RSA key too weak or too large")))
        assertTrue("observação" in declarationFailureText(IllegalArgumentException("declaration payload too large")))
        assertTrue("certificado" in declarationFailureText(IllegalArgumentException("file too large")))
        assertTrue("Nada foi registrado" in declarationFailureText(IllegalStateException("anything else")))
        assertTrue("Nada foi registrado" in declarationFailureText(IllegalStateException()))
    }

    @Test
    fun signedCopyFailuresAreExplained() {
        assertTrue("não é um PDF" in SigningStrings.failure(IllegalArgumentException("not a PDF file")))
        assertTrue("incompleto" in SigningStrings.failure(IllegalArgumentException("incomplete PDF")))
        assertTrue("original" in SigningStrings.failure(IllegalArgumentException("signed copy must differ from READY bytes")))
        assertEquals(AdvancedStrings.noSpace, SigningStrings.failure(IllegalStateException("write failed: ENOSPC")))
    }
}
