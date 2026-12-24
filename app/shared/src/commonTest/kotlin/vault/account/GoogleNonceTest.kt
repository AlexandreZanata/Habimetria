package vault.account

import kotlin.test.*

class GoogleNonceTest {
    // Test vector of docs/03-architecture/google_sign_in.md, used by the server too.
    @Test fun theTwoFormsFollowTheContract() {
        val nonce = GoogleNonce(ByteArray(32) { it.toByte() })
        assertEquals("AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8", nonce.value)
        assertEquals("Yw3NKWbEM2aRElRIu7JbT_QSpJxzLbLIq8G4WBvXEN0", nonce.digest)
    }
    @Test fun onlyThirtyTwoBytesAreANonce() {
        for (size in listOf(0, 31, 33)) assertFailsWith<IllegalArgumentException> { GoogleNonce(ByteArray(size)) }
    }
}
