package vault.account

import okio.ByteString
import okio.ByteString.Companion.toByteString

/** The 32 random bytes of one entry, in the two forms that travel. */
class GoogleNonce(random: ByteArray) {
    init { require(random.size == 32) }
    private val bytes = random.toByteString()

    /** For our server, together with the token: [GoogleAnswer.Identity.nonce]. */
    val value: String = bytes.unpadded()

    /** For Google, before: the digest of the bytes, not of their text. */
    val digest: String = bytes.sha256().unpadded()

    override fun toString() = "[nonce redacted]"

    // okio completes base64url with '=', which neither side accepts.
    private fun ByteString.unpadded() = base64Url().trimEnd('=')
}
