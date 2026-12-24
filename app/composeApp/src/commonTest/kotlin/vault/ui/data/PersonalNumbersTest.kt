package vault.ui.data

import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PersonalNumbersTest {
    @Test
    fun cpfShowsOnlyThePunctuationItReached() {
        val mask = cpfMask(concealed = false)
        assertEquals("", mask.format(""))
        assertEquals("529", mask.format("529"))
        assertEquals("529.9", mask.format("5299"))
        assertEquals("529.982.247-25", mask.format("52998224725"))
    }

    @Test
    fun coveredCpfKeepsTheLastTwoDigits() {
        assertEquals("•••.•••.•••-25", cpfMask(concealed = true).format("52998224725"))
    }

    @Test
    fun cpfIsStoredPunctuatedOnlyWhenComplete() {
        assertEquals("529.982.247-25", cpfToStore("52998224725"))
        assertEquals("529.982.247-25", cpfToStore("529.982.247-25"))
        assertEquals("5299", cpfToStore("529.9"))
        assertEquals("", cpfToStore(""))
        assertEquals("52998224725", cpfDigits("529.982.247-25999"))
        assertTrue(cpfComplete("529.982.247-25"))
        assertFalse(cpfComplete("529.982.247-2"))
    }

    @Test
    fun phoneGetsPunctuationOnlyWhenBrazilian() {
        assertEquals("(65) 3322-1100", phoneToStore("6533221100"))
        assertEquals("(65) 99322-1100", phoneToStore("65993221100"))
        assertEquals("+351 912 345 678", phoneToStore("+351 912 345 678"))
        assertEquals("659932", phoneToStore("659932"))
        assertNull(phoneMask("+5565993221100"))
    }

    @Test
    fun storedPhoneCanBeEditedAgainAsDigits() {
        assertEquals("65993221100", phoneToType("(65) 99322-1100"))
        assertEquals("+351 912", phoneToType("+351 912"))
    }

    @Test
    fun cursorStaysBesideTheDigitItWasOn() {
        for (length in 0..11) {
            val digits = "52998224725".take(length)
            val shown = cpfMask(concealed = false).filter(AnnotatedString(digits))
            val offsets = (0..length).map(shown.offsetMapping::originalToTransformed)
            assertEquals(offsets.sorted(), offsets)
            assertEquals(shown.text.length, offsets.last())
            assertEquals((0..length).toList(), offsets.map(shown.offsetMapping::transformedToOriginal))
            // Every place on screen maps back into the text.
            (0..shown.text.length).forEach { assertTrue(shown.offsetMapping.transformedToOriginal(it) in 0..length) }
        }
    }
}
