package vault.local

import okio.ByteString.Companion.decodeHex
import kotlin.test.*

// Public test chain and signature generated independently with Python
// cryptography. The private keys were never written to disk.
class CertificateCompatibilityTest {
    private val holder =
        "308201353081dda003020102020102300a06082a8648ce3d04030230123110300e06035504030c0754657374204341301e17" +
        "0d3139303130313030303030305a170d3231303130313030303030305a30163114301206035504030c0b5465737420686f6c" +
        "6465723059301306072a8648ce3d020106082a8648ce3d03010703420004534d0d665b9661c67b5792e42dc271b436a66973" +
        "7255a6b8e3d2e87060560c6bd81636b186b5d5d238a44ecd8ff813875c2348fa48c40bc7ad36ad733d7e6d0da320301e300c" +
        "0603551d130101ff04023000300e0603551d0f0101ff040403020780300a06082a8648ce3d040302034700304402200bdd23" +
        "16c5b520c63e225f85ffe973c5a4c2ea0be719541ec3a785fac92eef0e0220535937adebb63f0af24a46d70da180d76bc76e" +
        "8b06bca717705cd38ec95d5aec"
    private val parent =
        "308201353081dca003020102020101300a06082a8648ce3d04030230123110300e06035504030c0754657374204341301e17" +
        "0d3139303130313030303030305a170d3231303130313030303030305a30123110300e06035504030c075465737420434130" +
        "59301306072a8648ce3d020106082a8648ce3d030107034200046f8f2b2c4fa1d1e6b9d213a280a2e65a520a2a64db0a12ae" +
        "c6125dc483fab435ba482e7bee2988045e22bb39b2020c4d9a67118fb6f247918db52274731fa02ca3233021300f0603551d" +
        "130101ff040530030101ff300e0603551d0f0101ff040403020106300a06082a8648ce3d0403020348003045022036b580b0" +
        "0910ff70a493f81f01ae2acdedc4e6cc3a511f0cf0d07778f6cb13ad0221009c9a00f94ab7e4b06874a8a5c9af88abdf0fae" +
        "5482704a637e591db2ea4b145d"
    private val signature =
        "3045022100ed1f61952f846db12d64765a251395e49681802ed787e23f434d22b55e8ea148022003a2fa8e3ca30431572d22" +
        "57493f212ae44b9ed8b0d2f94cdd2592153db57557"

    @Test fun aForeignCertificateProofRemainsCheckableAfterExpiry() {
        val proof = CertificateProof(listOf(holder, parent), "SHA256withECDSA", signature)
        val message = "declaration".encodeToByteArray()
        val signer = assertNotNull(personalCertificateSigner())
        val fields = CertificateFields(holder.decodeHex())
        CertificateFields(parent.decodeHex()).requireIssuerOf(fields)
        assertEquals(proof.algorithm, fields.declarationAlgorithm())
        val identity = assertNotNull(signer.verify(proof, message))
        assertEquals(fields.identity(), identity)
        assertEquals("CN=Test holder", identity.subject)
        assertEquals("2021-01-01T00:00:00Z", identity.validUntil)
        val status = certificateStatus(proof, message).second
        assertTrue(status.cryptographicValid && status.chainValid && status.expiredAtDevice)
        assertEquals(CERT_TRUST_UNKNOWN, status.trust)
        assertNull(signer.verify(proof, message + 1.toByte()))
        assertNull(signer.verify(proof.copy(chain = listOf(parent, holder)), message))
        assertNull(signer.verify(proof.copy(signature = signature.dropLast(2)), message))
        assertNull(signer.verify(proof.copy(chain = listOf(holder, holder)), message))
        assertFails { CertificateFields(parent.decodeHex()).declarationAlgorithm() }
    }
}
