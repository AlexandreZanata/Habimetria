package vault.ui.concluded

import kotlin.test.Test
import kotlin.test.assertEquals

class SignedCopyStateTest {
    @Test
    fun aWholeCopyIsNeverCalledDamagedBecauseTheOriginalChanged() {
        val whole = "%PDF-1.7\nsigned\n%%EOF".encodeToByteArray()
        assertEquals(SignedCopyState.KEPT, signedCopyState(matchesOriginal = true) { error("not needed") })
        assertEquals(SignedCopyState.ORIGINAL_CHANGED, signedCopyState(matchesOriginal = false) { whole })
        assertEquals(SignedCopyState.DAMAGED, signedCopyState(matchesOriginal = false) { whole.copyOf(12) })
    }
}
