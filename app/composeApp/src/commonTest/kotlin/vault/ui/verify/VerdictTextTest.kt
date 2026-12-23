package vault.ui.verify

import vault.local.FileStatus
import vault.local.IssuerTrust
import vault.local.PackageVerdict
import vault.local.ReportVerification
import vault.ui.components.NoticeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerdictTextTest {
    private val intact = ReportCheck(
        readable = true, pdf = FileStatus.OK, data = FileStatus.OK, receipt = FileStatus.OK, photos = PhotoCheck(12),
        signatureValid = true, declarationsIntact = true, declarations = emptyList(), signerKeyId = "0011",
    )

    @Test
    fun intactFilesAreReportedPlainlyAndNothingElseIs() {
        val text = verdictText(intact, local = false)
        assertEquals(NoticeKind.SUCCESS, text.kind)
        assertEquals(VerifyStrings.intactTitle, text.title)
        assertEquals(emptyList(), text.problems)
        assertEquals(VerifyStrings.intactLocal, verdictText(intact, local = true).body)
    }

    @Test
    fun everyCombinationThatIsNotIntactNamesAProblem() {
        val flags = listOf(true, false)
        for (pdf in FileStatus.entries) for (data in FileStatus.entries) for (receipt in FileStatus.entries)
            for (photos in listOf(PhotoCheck(12), PhotoCheck(12, 1, 0, false), PhotoCheck(12, 0, 2, false), PhotoCheck(12, intact = false)))
                for (signature in flags) for (declarations in flags) for (local in flags) {
                    val check = intact.copy(
                        pdf = pdf, data = data, receipt = receipt, photos = photos,
                        signatureValid = signature, declarationsIntact = declarations,
                    )
                    val text = verdictText(check, local)
                    assertEquals(check.intact, text.kind == NoticeKind.SUCCESS, "$check")
                    assertEquals(check.intact, text.problems.isEmpty(), "$check")
                }
    }

    @Test
    fun eachFailureHasItsOwnSentence() {
        fun problems(check: ReportCheck) = verdictText(check, local = false).problems
        assertEquals(listOf(VerifyStrings.pdfMissing), problems(intact.copy(pdf = FileStatus.MISSING)))
        assertEquals(listOf(VerifyStrings.pdfChanged), problems(intact.copy(pdf = FileStatus.MODIFIED)))
        assertEquals(listOf(VerifyStrings.dataMissing), problems(intact.copy(data = FileStatus.MISSING)))
        assertEquals(listOf(VerifyStrings.dataChanged), problems(intact.copy(data = FileStatus.MODIFIED)))
        assertEquals(listOf(VerifyStrings.signatureFails), problems(intact.copy(signatureValid = false)))
        assertEquals(listOf(VerifyStrings.declarationsFail), problems(intact.copy(declarationsIntact = false)))
        assertEquals(
            listOf("Falta 1 foto ou anexo.", "2 fotos ou anexos foram alterados."),
            problems(intact.copy(photos = PhotoCheck(12, 1, 2, false))),
        )
    }

    @Test
    fun aFileThatCannotBeReadIsNotCalledAltered() {
        val unreadable = PackageVerdict(
            FileStatus.MODIFIED, FileStatus.MODIFIED, FileStatus.MODIFIED, 0, emptyList(), emptyList(), false,
            IssuerTrust.UNKNOWN, declarationsIntact = false,
        )
        val text = verdictText(packageCheck(unreadable), local = false)
        assertEquals(VerifyStrings.unreadableTitle, text.title)
        assertEquals(emptyList(), text.problems)
    }

    @Test
    fun theLocalCheckSeparatesAMissingPdfFromAnAlteredOne() {
        val failed = ReportVerification(pdfIntact = false, manifestOk = true, receiptOk = true)
        assertEquals(FileStatus.MISSING, localCheck(failed, pdfExists = false, 12, "0011", emptyList()).pdf)
        assertEquals(FileStatus.MODIFIED, localCheck(failed, pdfExists = true, 12, "0011", emptyList()).pdf)
        assertTrue(localCheck(ReportVerification(true, true, true), pdfExists = true, 12, "0011", emptyList()).intact)
        assertFalse(localCheck(ReportVerification(true, true, true, originalsIntact = false), true, 12, "0011", emptyList()).intact)
    }

    @Test
    fun noWordingPromisesMoreThanIntegrity() {
        val texts = listOf(true, false).flatMap { local ->
            verdictText(intact, local).let { listOf(it.title, it.body) }
        } + VerifyStrings.shows + IssuerStrings.knownBody + IssuerStrings.certified
        texts.forEach { text ->
            listOf("autêntic", "válido", "verdadeir", "validade jurídica", "garant").forEach { assertFalse(it in text.lowercase(), text) }
        }
    }
}
