package vault.local

import java.nio.file.Files
import java.security.KeyStore
import java.security.cert.X509Certificate
import okio.ByteString.Companion.toByteString
import kotlin.test.*

class CertificateFieldsTest {
    @Test fun androidProofAndAppleMetadataAgree() {
        val directory = Files.createTempDirectory("vault-fields").toFile()
        try {
            val file = syntheticCertificate(directory)
            val password = "test-password".toCharArray()
            val store = KeyStore.getInstance("PKCS12")
            file.inputStream().use { store.load(it, password) }
            val leaf = store.getCertificate("test") as X509Certificate
            val fields = CertificateFields(leaf.encoded.toByteString())
            val signer = requireNotNull(personalCertificateSigner())
            assertEquals(signer.inspect(file.path, password), fields.identity())
            assertEquals("SHA256withRSA", fields.declarationAlgorithm())
            assertContentEquals(leaf.tbsCertificate, fields.signed.toByteArray())
            assertContentEquals(leaf.signature, fields.signature.toByteArray())
            assertFails { fields.requireIssuerOf(fields) }
            assertFails { CertificateFields((leaf.encoded + 0.toByte()).toByteString()) }
            assertFails { CertificateFields(leaf.encoded.copyOf(50).toByteString()) }
            val weak = syntheticCertificate(directory, 1024)
            weak.inputStream().use { store.load(it, "test-password".toCharArray()) }
            assertFails { CertificateFields(store.getCertificate("test").encoded.toByteString()).declarationAlgorithm() }
        } finally {
            directory.deleteRecursively()
        }
    }
}
