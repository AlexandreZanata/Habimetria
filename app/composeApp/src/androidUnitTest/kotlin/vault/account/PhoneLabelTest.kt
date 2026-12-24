package vault.account

import kotlin.test.Test
import kotlin.test.assertEquals

class PhoneLabelTest {
    @Test fun aPhoneIsCalledByMakerAndModel() {
        assertEquals("Samsung SM-A155M", phoneLabel("samsung", "SM-A155M"))
        assertEquals("Motorola moto g54 5G", phoneLabel("motorola", "moto g54 5G"))
        assertEquals("ASUS_X00TD", phoneLabel("asus", "ASUS_X00TD"), "the model already says it")
        assertEquals("Pixel 9", phoneLabel("", " Pixel 9 "))
        assertEquals("", phoneLabel("", ""), "the shared code then uses the platform")
    }
}
