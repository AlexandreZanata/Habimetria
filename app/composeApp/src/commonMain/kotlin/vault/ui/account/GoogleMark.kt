package vault.ui.account

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Google's `G`, with the paths and the colors of the buttons published at
// https://developers.google.com/identity/branding-guidelines. It is a brand
// of Google LLC: never recolored, stretched or drawn in another way.
internal val GOOGLE_MARK_PARTS = listOf(
    Color(0xFF4285F4) to
        "M29.6 20.2273C29.6 19.5182 29.5364 18.8364 29.4182 18.1818H20V22.05H25.3818C25.15 23.3 24.4455 24.3591 23.3864 25.0682" +
        "V27.5773H26.6182C28.5091 25.8364 29.6 23.2727 29.6 20.2273Z",
    Color(0xFF34A853) to
        "M20 30C22.7 30 24.9636 29.1045 26.6181 27.5773L23.3863 25.0682C22.4909 25.6682 21.3454 26.0227 20 26.0227" +
        "C17.3954 26.0227 15.1909 24.2636 14.4045 21.9H11.0636V24.4909C12.7091 27.7591 16.0909 30 20 30Z",
    Color(0xFFFBBC04) to
        "M14.4045 21.9C14.2045 21.3 14.0909 20.6591 14.0909 20C14.0909 19.3409 14.2045 18.7 14.4045 18.1V15.5091H11.0636" +
        "C10.3864 16.8591 10 18.3864 10 20C10 21.6136 10.3864 23.1409 11.0636 24.4909L14.4045 21.9Z",
    Color(0xFFE94235) to
        "M20 13.9773C21.4681 13.9773 22.7863 14.4818 23.8227 15.4727L26.6909 12.6045C24.9591 10.9909 22.6954 10 20 10" +
        "C16.0909 10 12.7091 12.2409 11.0636 15.5091L14.4045 18.1C15.1909 15.7364 17.3954 13.9773 20 13.9773Z",
)

internal val GoogleMark: ImageVector by lazy {
    // In Google's file the mark starts at 10, 10 of a 40 by 40 button.
    val start = -10f
    ImageVector.Builder("GoogleMark", 20.dp, 20.dp, 20f, 20f)
        .addGroup(translationX = start, translationY = start)
        .apply { GOOGLE_MARK_PARTS.forEach { (color, path) -> addPath(addPathNodes(path), fill = SolidColor(color)) } }
        .clearGroup()
        .build()
}
