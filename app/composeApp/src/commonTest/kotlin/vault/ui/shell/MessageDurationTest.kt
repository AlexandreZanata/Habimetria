package vault.ui.shell

import androidx.compose.material3.SnackbarDuration
import kotlin.test.Test
import kotlin.test.assertEquals

class MessageDurationTest {
    @Test
    fun whatTakesTimeToReadOrAnswerStaysLonger() {
        assertEquals(SnackbarDuration.Short, messageDuration("Cômodo removido", null))
        assertEquals(SnackbarDuration.Long, messageDuration("PDF removido", "Desfazer"))
        assertEquals(SnackbarDuration.Long, messageDuration("a".repeat(61), null))
    }
}
