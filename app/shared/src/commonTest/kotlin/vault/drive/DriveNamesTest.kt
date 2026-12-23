package vault.drive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DriveNamesTest {
    private val noon = "2026-12-23T12:00:00Z"

    @Test fun foldersReadLikeThePaper() {
        assertEquals("Rua das Flores, 42, Apto 101 - Centro", propertyFolderName("Rua das Flores, 42, Apto 101 — Centro"))
        assertEquals("Vistoria de entrada - 2026-12-23", inspectionFolderName("entry", noon))
        assertEquals("Vistoria de saída - 2026-12-23", inspectionFolderName("exit", noon))
        assertEquals("Vistoria técnica", inspectionFolderName("technical", "unreadable"))
        assertEquals("01 Sala", roomFolderName(1, 2, "Sala"))
    }

    @Test fun numbersKeepTheOrderInEveryProgram() {
        assertEquals("007 Teto.jpg", photoFileName(7, 120, "Teto", "image/jpeg"))
        assertEquals("07 Teto.png", photoFileName(7, 99, "Teto", "image/PNG"))
        assertEquals("01 Teto.bin", photoFileName(1, 1, "Teto", ""))
    }

    @Test fun aBrokenTypeNeverReachesARequest() {
        assertEquals("image/heic", photoMime("image/HEIC"))
        for (broken in listOf("", "image", "image/", "image/jpeg\nX: 1", "foto do celular")) {
            assertEquals("application/octet-stream", photoMime(broken))
        }
        assertEquals("01 Teto.bin", photoFileName(1, 1, "Teto", photoMime("")))
    }

    @Test fun whatAComputerRefusesNeverReachesTheName() {
        assertEquals("Rua A B 12-B", propertyFolderName(" ../Rua \"A\":\n<B>|?* 12/B\u202E. "))
        for (nothing in listOf("", " ... ", ", ,", "/", "?*|", "\u200B")) assertEquals("Imóvel", propertyFolderName(nothing))
        assertEquals("03 Ambiente", roomFolderName(3, 3, "/"))
    }

    @Test fun longNamesAreShortenedWithoutBrokenCharacters() {
        for (text in listOf("Rua dos Ipês, ".repeat(20), "🏠".repeat(90), "a".repeat(300))) {
            val name = propertyFolderName(text)
            assertTrue(name.length in 55..60, name)
            assertEquals(name, name.encodeToByteArray().decodeToString())
            assertTrue(name.last() !in " .,-", name)
            assertTrue(roomFolderName(1, 1, text).length <= 43)
        }
    }
}
