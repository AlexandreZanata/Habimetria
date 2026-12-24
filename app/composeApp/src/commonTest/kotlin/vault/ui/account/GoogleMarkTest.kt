package vault.ui.account

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Values of https://developers.google.com/identity/branding-guidelines. They
// are a condition for using the button, not a choice of the app.
class GoogleMarkTest {
    @Test
    fun theMarkKeepsTheColorsOfGoogle() {
        assertEquals(listOf(0xFF4285F4, 0xFF34A853, 0xFFFBBC04, 0xFFE94235).map { Color(it) }, GOOGLE_MARK_PARTS.map { it.first })
        assertEquals(20f to 20f, GoogleMark.viewportWidth to GoogleMark.viewportHeight)
        assertTrue(GOOGLE_MARK_PARTS.all { it.second.endsWith("Z") })
    }

    @Test
    fun theButtonKeepsTheColorsOfGoogleInBothAppearances() {
        assertEquals(listOf(Color(0xFFFFFFFF), Color(0xFF747775), Color(0xFF1F1F1F)), GoogleLight.run { listOf(ground, border, text) })
        assertEquals(listOf(Color(0xFF131314), Color(0xFF8E918F), Color(0xFFE3E3E3)), GoogleDark.run { listOf(ground, border, text) })
        assertEquals("Continuar com o Google", EntryStrings.continueWithGoogle)
    }
}
