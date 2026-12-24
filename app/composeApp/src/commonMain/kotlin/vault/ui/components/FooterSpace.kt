package vault.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf

// Pixels taken by the pinned footer on screen, so a short message never
// covers the button the user needs next. While one screen replaces another
// two footers exist, each with its own `owner`.
@Stable
class FooterSpace {
    private val heights = mutableStateMapOf<Any, Int>()
    val height: Int get() = heights.values.maxOrNull() ?: 0

    fun take(owner: Any, height: Int) {
        heights[owner] = height
    }

    fun release(owner: Any) {
        heights.remove(owner)
    }
}

val LocalFooterSpace = staticCompositionLocalOf { FooterSpace() }
