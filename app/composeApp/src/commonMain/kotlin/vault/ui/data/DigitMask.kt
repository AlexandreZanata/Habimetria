package vault.ui.data

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

private const val HIDDEN_DIGIT = '•'

// Shows digits inside a pattern such as ###.###.###-## while the text
// being edited keeps only the digits. `hidden` covers that many from the
// start.
internal data class DigitMask(val pattern: String, val hidden: Int = 0) : VisualTransformation {
    private class Shown(val text: String, val ends: List<Int>)

    fun format(digits: String): String = show(digits).text

    // Separators appear only once there is a digit after them, so the
    // cursor always sits beside the last one typed.
    private fun show(digits: String): Shown {
        val out = StringBuilder()
        val ends = mutableListOf<Int>()
        val slots = pattern.iterator()
        digits.forEachIndexed { index, digit ->
            while (slots.hasNext()) {
                val slot = slots.nextChar()
                if (slot == '#') break
                out.append(slot)
            }
            out.append(if (index < hidden) HIDDEN_DIGIT else digit)
            ends += out.length
        }
        return Shown(out.toString(), ends)
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val shown = show(text.text)
        return TransformedText(AnnotatedString(shown.text), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = if (offset <= 0) 0 else shown.ends[minOf(offset, shown.ends.size) - 1]

            override fun transformedToOriginal(offset: Int): Int = shown.ends.count { it <= offset }
        })
    }
}
