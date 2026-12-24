package vault.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LicenseNoticesTest {
    @Test
    fun blocksBecomeTitlesAndParagraphs() {
        val notices = parseLicenseNotices("Okio\nApache License 2.0\n\nCopyright 2013\nSquare, Inc.\n---\nManrope\n\nSIL Open Font License\n")
        assertEquals(
            listOf(
                LicenseNotice("Okio", listOf("Apache License 2.0", "Copyright 2013\nSquare, Inc.")),
                LicenseNotice("Manrope", listOf("SIL Open Font License")),
            ),
            notices,
        )
    }

    @Test
    fun windowsLineBreaksAndBlankEdgesDoNotMatter() {
        assertEquals(
            listOf(LicenseNotice("Room", listOf("Apache")), LicenseNotice("Ktor", emptyList())),
            parseLicenseNotices("\r\n\r\nRoom\r\n\r\nApache\r\n\r\n---\r\n\r\nKtor\r\n---\r\n"),
        )
    }

    // A rule drawn with dashes inside a licence is text, not a separator.
    @Test
    fun onlyThreeDashesAloneSeparateBlocks() {
        val notice = parseLicenseNotices("Lib\n----------\na --- b\n--- c").single()
        assertEquals(listOf("----------\na --- b\n--- c"), notice.paragraphs)
    }

    @Test
    fun anEmptyFileHasNoNotices() {
        assertTrue(parseLicenseNotices("").isEmpty())
        assertTrue(parseLicenseNotices("---\n\n---\n").isEmpty())
    }
}
