package vault.local

import kotlin.test.*

class ReportFileNameTest {
    // Noon UTC is the same calendar day from UTC-12 to UTC+11.
    private val noon = "2026-12-22T12:00:00.123Z"

    @Test fun namesTheTypeAddressAndDate() {
        assertEquals("Vistoria de entrada - Rua Acácias 120 - 2026-12-22.pdf",
            reportFileName("entry", "Rua Acácias, 120", noon, 1, "pdf"))
        assertEquals("Vistoria de saída - Rua Acácias 120 - 2026-12-22 - v3.zip",
            reportFileName("exit", "Rua Acácias, 120", noon, 3, ".ZIP"))
        assertEquals("Vistoria técnica - 2026-12-22.pdf", reportFileName("technical", " ", noon, 1, "pdf"))
    }

    @Test fun dateIsTheOnePrintedInTheReport() {
        val lateEvening = "2026-12-23T01:30:00Z"
        val (day, month, year) = formatSealedAtDevice(lateEvening).take(10).split('/')
        assertTrue("$year-$month-$day" in reportFileName("entry", "Rua", lateEvening, 1, "pdf"))
        assertEquals("Vistoria de entrada - Rua.pdf", reportFileName("entry", "Rua", "not-a-date", 1, "pdf"))
    }

    @Test fun refusedCharactersNeverReachTheName() {
        val name = reportFileName("entry", "../Rua \"A\":\n<B>|C?* 12/B\\\u202Egpj\u0000 .", noon, 1, "pdf")
        assertEquals("Vistoria de entrada - Rua A B C 12-B- gpj - 2026-12-22.pdf", name)
        assertTrue(name.none { it in "<>:\"/\\|?*" || it.isISOControl() })
    }

    @Test fun longAddressIsShortenedAndTheRestIsKept() {
        listOf("Rua dos Ipês ".repeat(40), "🏠".repeat(90), "住".repeat(200), "a".repeat(500)).forEach { label ->
            val name = reportFileName("exit", label, noon, 12, "pdf")
            assertTrue(name.length <= 120 && name.encodeToByteArray().size <= 240, name)
            assertTrue(name.startsWith("Vistoria de saída - ") && name.endsWith(" - 2026-12-22 - v12.pdf"), name)
            assertEquals(name, name.encodeToByteArray().decodeToString(), "no broken character")
        }
    }
}
