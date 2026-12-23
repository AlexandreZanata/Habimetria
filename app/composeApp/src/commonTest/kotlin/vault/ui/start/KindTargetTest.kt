package vault.ui.start

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.KIND_TECHNICAL

class KindTargetTest {
    @Test
    fun onlyEntryAndTechnicalCorrectEachOther() {
        assertEquals(KIND_TECHNICAL, kindTarget(KIND_ENTRY, hasLinkedExit = false))
        assertEquals(KIND_ENTRY, kindTarget(KIND_TECHNICAL, hasLinkedExit = false))
        assertNull(kindTarget(KIND_EXIT, hasLinkedExit = false))
        assertNull(kindTarget(KIND_ENTRY, hasLinkedExit = true))
    }
}
