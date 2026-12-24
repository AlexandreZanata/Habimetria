package vault.local

import vault.local.db.LocalEvidence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val rawInstant = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}""")

class PdfClaimsTest {
    private val fixed = planEvidence(1).copy(
        latitude = -12.736, longitude = -55.717, accuracyM = 8.5f, locationStatus = "PRECISE", fixAgeMs = 12_000,
        provider = "gps", accuracyLevel = "fine", mockSignal = "NOT_INDICATED", fixTimeDevice = "2026-12-22T18:29:48Z",
    )

    private fun claims(evidence: LocalEvidence, hasFindings: Boolean = false) = evidence.reportClaimLines(hasFindings)

    @Test
    fun timesUseTheRecordedOffsetAndSayWhoInformedThem() {
        assertTrue("Captura: 22/12/2026 às 14:30 (UTC-4) · hora informada pelo dispositivo" in claims(fixed))
        assertTrue("Leitura da localização: 22/12/2026 às 14:29 · 12 s antes da foto · permissão precisa · fonte: GPS" in claims(fixed))
        assertTrue("Captura: 23/12/2026 às 00:15 (UTC+5:45)" in claims(fixed.copy(deviceUtcOffsetMinutes = 345)))
        val noOffset = claims(fixed.copy(deviceUtcOffsetMinutes = null))
        assertTrue("Captura: 22/12/2026 às 18:30 UTC (fuso do dispositivo não registrado) · hora informada pelo dispositivo" in noOffset)
        // iOS stores the reading time in its own format.
        assertTrue("22/12/2026 às 14:29" in claims(fixed.copy(fixTimeDevice = "2026-12-22 18:29:48 +0000")))
        assertEquals("quando?", deviceTimeText("quando?", -240))
        assertEquals(listOf("UTC", "UTC-4", "UTC-3:30", "UTC+5:45"), listOf(0, -240, -210, 345).map(::utcOffsetText))
    }

    @Test
    fun noRawInstantReachesThePagesOutsideTheTechnicalSection() {
        val details = ReportDetails(profile = "technical", authorName = "Autora", council = "CAU", councilState = "MT",
            context = ReportContext(inspectionDate = "2026-12-22"),
            professionalReview = ProfessionalReview(true, true, true, "Portal do conselho", "2026-12-20"))
        val model = planModel(listOf(PlanRoom("Sala", listOf(ShotCategory.OVERVIEW))), details = details, kind = KIND_TECHNICAL,
            evidence = { fixed.copy(id = it.id, roomId = it.roomId) })
        val pages = paginateModel(model, landscapePhoto)
        val technical = pages.indexOfFirst { page -> page.items.any { it is PageItem.Qr } }
        val body = pages.take(technical).printed()
        assertFalse(rawInstant.containsMatchIn(body), body)
        assertFalse(Regex("""\d{4}-\d{2}-\d{2}""").containsMatchIn(body), body)
        assertTrue("Portal do conselho · 20/12/2026" in body)
        val stamps = pages.flatMap { it.items }.filterIsInstance<PageItem.Photo>().flatMap { it.entry.stampLines }
        assertTrue(stamps.any { it.startsWith("22/12/2026 às 14:30") }, "$stamps")
        assertFalse(stamps.any(rawInstant::containsMatchIn), "$stamps")
        // The stored seal instant stays only where it is compared with the Manifest.
        val appendix = pages.drop(technical).lines().joinToString(" ")
        assertTrue("Lacre no dispositivo: ${formatSealedAtDevice(PLAN_CAPTURED_AT)}, hora informada pelo dispositivo" in appendix)
        assertEquals(1, appendix.split(PLAN_CAPTURED_AT).size - 1)
    }

    // The rental form asks "Confirmo que revisei estes dados", nothing else.
    @Test
    fun onlyATechnicalReportSaysThatAuthorshipWasConfirmed() {
        fun identification(profile: String, kind: String) = paginateModel(planModel(listOf(PlanRoom("Sala", listOf(null))), kind = kind,
            details = ReportDetails(profile = profile, authorName = "Autora", authorAcknowledged = true)), landscapePhoto)[1].texts().joinToString(" ") { it.text }
        val rental = identification("rental", KIND_ENTRY)
        assertTrue("O responsável confirmou que revisou os dados antes do lacre no dispositivo." in rental, rental)
        assertFalse("confirmou a autoria" in rental, rental)
        assertTrue("confirmou a autoria e revisou os dados" in identification("technical", KIND_TECHNICAL))
    }

    @Test
    fun digestsArePrintedOnlyInTheTechnicalSection() {
        val document = ResponsibilityDocument("doc", "rrt.pdf", 10, "b".repeat(64))
        val details = ReportDetails(profile = "technical", authorName = "Autora", responsibilityDocument = document)
        val pages = paginateModel(planModel(listOf(PlanRoom("Sala", listOf(ShotCategory.OVERVIEW))), details = details, kind = KIND_TECHNICAL), landscapePhoto)
        val technical = pages.indexOfFirst { page -> page.items.any { it is PageItem.Qr } }
        val body = pages.take(technical).printed()
        assertTrue("rrt.pdf" in body)
        assertFalse("SHA-256" in body || document.sha256 in body, body)
        assertTrue("DOCUMENTO DE RESPONSABILIDADE / rrt.pdf\n${document.sha256}" in pages.drop(technical).printed())
    }

    @Test
    fun missingLocationReadsAsWordsNeverAsACode() {
        fun absent(status: String) = claims(planEvidence(1).copy(locationStatus = status)).lines().last()
        assertEquals("Localização não permitida", absent("DENIED"))
        assertEquals("Localização desativada no dispositivo", absent("DISABLED"))
        for (status in listOf("UNAVAILABLE", "none", "PRECISE")) assertEquals("Localização não disponível", absent(status))
        val everything = LocationStatus.entries.joinToString("\n") {
            claims(fixed.copy(locationStatus = it.name, accuracyLevel = "coarse", provider = "vendor_x", mockSignal = "MOCKED")) + claims(planEvidence(1).copy(locationStatus = it.name))
        }
        for (code in LocationStatus.entries.map { it.name } + listOf("MOCKED", "coarse", "vendor_x", "capture")) {
            assertFalse(Regex("\\b$code\\b").containsMatchIn(everything), code)
        }
    }

    @Test
    fun readingsStayExplicitWithoutAccusingOrCertifying() {
        assertTrue("precisão estimada de 8,5 m" in claims(fixed))
        assertTrue("(aproximada)" in claims(fixed.copy(locationStatus = "APPROXIMATE")))
        assertTrue("2 min antes da foto (leitura antiga)" in claims(fixed.copy(fixAgeMs = 120_000)))
        assertTrue("tempo até a foto não informado" in claims(fixed.copy(fixAgeMs = null)))
        assertTrue("Isso não confirma a localização." in claims(fixed))
        assertTrue("A marcação não avalia a foto nem quem a fez." in claims(fixed.copy(isMocked = true)))
        assertTrue("não informa se a leitura é simulada" in claims(fixed.copy(mockSignal = null)))
        assertFalse("simulada" in claims(planEvidence(1)))
        val apart = claims(fixed.copy(exifLatitude = -15.0, exifLongitude = -56.0))
        assertTrue("(EXIF): -15" in apart && "As duas localizações diferem em mais de 100 m." in apart)
    }

    @Test
    fun aPhotoImportedFromAnOldVersionDoesNotClaimACaptureTime() {
        val imported = planEvidence(1, category = null).copy(origin = "migrated-queue", deviceUtcOffsetMinutes = null)
        assertTrue("hora da captura não registrada" in claims(imported))
        assertFalse("Captura:" in claims(imported))
        assertEquals("Rua A", photoStampLines(imported, "Rua A").first())
        assertEquals(listOf("22/12/2026 às 14:30 (dispositivo)", "Rua A", "Localização não permitida"), photoStampLines(planEvidence(1), "Rua A"))
    }

    @Test
    fun rotationForReadingIsStated() {
        assertTrue("Foto girada 90° para leitura. O arquivo original não mudou." in claims(fixed.copy(displayRotation = 90)))
        assertFalse("girada" in claims(fixed))
    }

    @Test
    fun problemNamesNeverPrintAStoredCode() {
        assertEquals("Trinca", reportProblemLabel("CRACK", null))
        assertEquals("Rachadura", reportProblemLabel("CRACK", "Rachadura"))
        assertEquals("Cupim", reportProblemLabel("custom:1", "Cupim"))
        assertEquals("Problema", reportProblemLabel("custom:1", "custom:1"))
        assertEquals("Problema", reportProblemLabel("custom:1", null))
    }
}
