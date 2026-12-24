package vault.ui.brand

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue
import vault.ui.DarkColors
import vault.ui.LightColors

private const val TEXT = 4.5f
private const val INDICATOR = 3f

private class Pair(val name: String, val ink: Color, val paper: Color, val minimum: Float)

// WCAG 2.2 AA for every pair the screens combine, in both appearances.
class ColorContrastTest {
    @Test
    fun lightPairsAreReadable() = check(LightColors, LightHabimetriaColors)

    @Test
    fun darkPairsAreReadable() = check(DarkColors, DarkHabimetriaColors)

    private fun check(material: ColorScheme, brand: HabimetriaColors) {
        val weak = (textPairs(material, brand) + indicatorPairs(material, brand)).mapNotNull {
            val ratio = contrast(it.ink, it.paper)
            if (ratio < it.minimum) "${it.name} $ratio < ${it.minimum}" else null
        }
        assertTrue(weak.isEmpty(), weak.joinToString("\n"))
    }

    private fun textPairs(m: ColorScheme, b: HabimetriaColors): List<Pair> {
        val papers = listOf(
            "background" to m.background, "surface" to m.surface, "surfaceVariant" to m.surfaceVariant,
            "container" to m.surfaceContainer, "containerHigh" to m.surfaceContainerHigh, "floating" to b.floating,
        )
        val inks = listOf(
            "onSurface" to m.onSurface, "onSurfaceVariant" to m.onSurfaceVariant,
            "primary" to m.primary, "error" to m.error, "title" to b.title,
        )
        return papers.flatMap { (paper, back) -> inks.map { (ink, color) -> Pair("$ink on $paper", color, back, TEXT) } } + listOf(
            Pair("onPrimary", m.onPrimary, m.primary, TEXT),
            Pair("onPrimaryContainer", m.onPrimaryContainer, m.primaryContainer, TEXT),
            Pair("onSecondaryContainer", m.onSecondaryContainer, m.secondaryContainer, TEXT),
            Pair("onErrorContainer", m.onErrorContainer, m.errorContainer, TEXT),
            Pair("inverse", m.inverseOnSurface, m.inverseSurface, TEXT),
            Pair("inversePrimary", m.inversePrimary, m.inverseSurface, TEXT),
            Pair("onChrome", b.onChrome, b.chrome, TEXT),
            Pair("onChromeTile", b.onChromeTile, b.chromeTile, TEXT),
            Pair("onFeatured", b.onFeatured, b.featured, TEXT),
            Pair("featuredAccent", b.featuredAccent, b.featured, TEXT),
            Pair("onFeaturedAction", b.onFeaturedAction, b.featuredAction, TEXT),
            Pair("onAction", b.onAction, b.action, TEXT),
            Pair("onDanger", b.onDanger, b.danger, TEXT),
            Pair("onMark", b.onMark, b.mark, TEXT),
            Pair("success", b.success, b.successContainer, TEXT),
            Pair("warning", b.warning, b.warningContainer, TEXT),
            Pair("text on success", m.onSurface, b.successContainer, TEXT),
            Pair("text on warning", m.onSurface, b.warningContainer, TEXT),
            Pair("text on error", m.onSurface, m.errorContainer, TEXT),
        )
    }

    private fun indicatorPairs(m: ColorScheme, b: HabimetriaColors) = listOf(
        Pair("field outline on background", m.outline, m.background, INDICATOR),
        Pair("field outline on surface", m.outline, m.surface, INDICATOR),
        Pair("button on background", b.action, m.background, INDICATOR),
        Pair("button on surface", b.action, m.surface, INDICATOR),
        Pair("danger on surface", b.danger, m.surface, INDICATOR),
        Pair("success icon on surface", b.success, m.surface, INDICATOR),
        Pair("warning icon on surface", b.warning, m.surface, INDICATOR),
        Pair("selected chip on surface", m.secondaryContainer, m.surface, INDICATOR),
    )

    private fun contrast(ink: Color, paper: Color): Float {
        val lighter = maxOf(ink.compositeOver(paper).luminance(), paper.luminance())
        val darker = minOf(ink.compositeOver(paper).luminance(), paper.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
