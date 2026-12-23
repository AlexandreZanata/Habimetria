package vault.ui.verify

import vault.local.CertificateIdentity
import vault.local.CertificateStatus
import vault.local.DeclarationCheck
import vault.local.DeclarationIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerifyTextTest {
    private val declaration = DeclarationCheck(
        DeclarationIntent.RECEIVED, "Ana", "locatária", "", "2026-12-22T18:30:00Z", valid = true, keyId = "00112233",
    )

    @Test
    fun aFailedImportSaysWhatToAskFor() {
        assertTrue("grande demais" in importFailureText(IllegalArgumentException("package too large")))
        assertTrue("arquivo original" in importFailureText(IllegalArgumentException("use original app ZIP (compressed ZIP unsupported)")))
        assertTrue("danificado" in importFailureText(IllegalArgumentException("ZIP checksum mismatch")))
        assertTrue("não é um ZIP" in importFailureText(IllegalArgumentException("invalid ZIP header")))
        assertTrue("não é um ZIP" in importFailureText(IllegalArgumentException("incomplete package")))
        assertTrue("espaço" in importFailureText(IllegalStateException("write failed: ENOSPC")))
        assertTrue("Não deu para abrir" in importFailureText(IllegalStateException("anything else")))
    }

    @Test
    fun aDeclarationWithoutACertificateNamesNoHolder() {
        val lines = declarationLines(declaration, SignerKnown.UNKNOWN, offsetMinutes = -180).associate { it.label to it.value }
        assertEquals(DeclarationText.signedByDevice, lines[DeclarationText.holder])
        assertEquals(DeclarationText.no, lines[DeclarationText.known])
        assertEquals(DeclarationText.noTime, lines[DeclarationText.time])
        assertEquals("22/12/2026 às 15:30, pelo relógio do aparelho", lines[DeclarationText.recorded])
        assertFalse(DeclarationText.validity in lines)
    }

    @Test
    fun certificateAnswersStaySeparate() {
        val signed = declaration.copy(
            certificate = CertificateIdentity("CN=Ana Silva:123,O=ICP-Brasil,C=BR", "CN=AC", "aa", "1", "2025-01-10T12:00:00Z", "2026-01-10T12:00:00Z"),
            certificateStatus = CertificateStatus(cryptographicValid = true, chainValid = false, expiredAtDevice = true, notYetValidAtDevice = false),
        )
        val lines = declarationLines(signed, SignerKnown.COMPARED, offsetMinutes = 0).associate { it.label to it.value }
        assertEquals("Ana Silva:123", lines[DeclarationText.holder])
        assertEquals(VerifyStrings.matches, lines[DeclarationText.signature])
        assertEquals(VerifyStrings.doesNotMatch, lines[DeclarationText.chain])
        assertTrue(DeclarationText.expired in lines.getValue(DeclarationText.validity))
        assertEquals(DeclarationText.notChecked, lines[DeclarationText.revocation])
        assertEquals(DeclarationText.yes, lines[DeclarationText.known])
    }

    @Test
    fun holderNamesSurviveUnusualSubjects() {
        assertEquals("Silva, Ana", certificateHolder("CN=Silva\\, Ana,O=Casa,C=BR"))
        assertEquals("Ana", certificateHolder("C=BR, O=Casa, CN=Ana"))
        assertEquals("O=Casa,C=BR", certificateHolder("O=Casa,C=BR"))
    }

    @Test
    fun codesAreReadInBlocks() = assertEquals("0011 2233 44", deviceCode("0011223344"))
}
