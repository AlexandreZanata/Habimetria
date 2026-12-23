package vault.ui.brand

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand roles that Material does not have. The pine header, bar and
// feature panel stay pine in both themes; filled buttons get their own
// tone because one color cannot be both a button and readable ink on a
// dark card. Screens read these tokens and never branch on the theme.
@Immutable
data class HabimetriaColors(
    val chrome: Color,
    val onChrome: Color,
    val chromeTile: Color,
    val onChromeTile: Color,
    val featured: Color,
    val onFeatured: Color,
    val featuredAccent: Color,
    val featuredAction: Color,
    val onFeaturedAction: Color,
    val action: Color,
    val onAction: Color,
    val danger: Color,
    val onDanger: Color,
    val title: Color,
    val mark: Color,
    val onMark: Color,
    val floating: Color,
    val shimmer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
)

private val Pine = Color(0xFF123D35)
private val Ivory = Color(0xFFF4F3EE)
private val Sage = Color(0xFFA7B8A7)

val LightHabimetriaColors = HabimetriaColors(
    chrome = Pine,
    onChrome = Color.White,
    chromeTile = Color.White,
    onChromeTile = Pine,
    featured = Pine,
    onFeatured = Ivory,
    featuredAccent = Sage,
    featuredAction = Ivory,
    onFeaturedAction = Pine,
    action = Pine,
    onAction = Ivory,
    danger = Color(0xFF9C3B2E),
    onDanger = Ivory,
    title = Pine,
    mark = Pine,
    onMark = Color.White,
    floating = Color(0xFFFBFAF6),
    shimmer = Color(0xFFFBFAF6).copy(alpha = 0.76f),
    success = Pine,
    successContainer = Color(0xFFE6EAE3),
    warning = Color(0xFF7A5200),
    warningContainer = Color(0xFFF6E9CC),
)

val DarkHabimetriaColors = HabimetriaColors(
    chrome = Pine,
    onChrome = Ivory,
    chromeTile = Ivory,
    onChromeTile = Pine,
    featured = Pine,
    onFeatured = Ivory,
    featuredAccent = Sage,
    featuredAction = Ivory,
    onFeaturedAction = Pine,
    action = Color(0xFF2F7F68),
    onAction = Color.White,
    danger = Color(0xFFBE5343),
    onDanger = Color.White,
    title = Ivory,
    mark = Color(0xFF1F4F44),
    onMark = Color(0xFFE8EFE9),
    floating = Color(0xFF303735),
    shimmer = Ivory.copy(alpha = 0.10f),
    success = Color(0xFF8FCBB8),
    successContainer = Color(0xFF1F4F44),
    warning = Color(0xFFE9C27A),
    warningContainer = Color(0xFF43361A),
)

internal val LocalHabimetriaColors = staticCompositionLocalOf { LightHabimetriaColors }

val MaterialTheme.brand: HabimetriaColors
    @Composable @ReadOnlyComposable get() = LocalHabimetriaColors.current
