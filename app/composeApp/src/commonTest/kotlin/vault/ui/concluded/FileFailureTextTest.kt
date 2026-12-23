package vault.ui.concluded

import vault.local.RenderingErrorException
import kotlin.test.Test
import kotlin.test.assertEquals

class FileFailureTextTest {
    // Stands for java.lang.OutOfMemoryError, matched by name in common code.
    private class OutOfMemoryError : Error("Failed to allocate a 48 byte allocation")

    @Test
    fun passingCausesAreNeverCalledTampering() {
        assertEquals(AdvancedStrings.noSpace, fileFailureText(IllegalStateException("write failed: ENOSPC"), "altered"))
        assertEquals(AdvancedStrings.noMemory, fileFailureText(RenderingErrorException(OutOfMemoryError()), "altered"))
        assertEquals("altered", fileFailureText(IllegalArgumentException("report verification failed"), "altered"))
    }
}
