@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import okio.ByteString
import platform.CoreFoundation.CFRelease
import platform.Security.*

// The final certificate is not a trust anchor. Validate each supplied link
// offline without fetching missing intermediates or trusting the device store.
internal fun checkCertificateChain(chain: List<CertificateFields>) {
    require(chain.map { it.encoded }.distinct().size == chain.size)
    chain.first().declarationAlgorithm()
    chain.zipWithNext().forEach { (child, parent) ->
        parent.requireIssuerOf(child)
        val scheme = when (child.signatureOid) {
            "2a864886f70d01010b" -> kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256
            "2a864886f70d01010c" -> kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA384
            "2a864886f70d01010d" -> kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA512
            "2a8648ce3d040302" -> kSecKeyAlgorithmECDSASignatureMessageX962SHA256
            "2a8648ce3d040303" -> kSecKeyAlgorithmECDSASignatureMessageX962SHA384
            "2a8648ce3d040304" -> kSecKeyAlgorithmECDSASignatureMessageX962SHA512
            else -> error("unsupported certificate signature")
        }
        parent.verifyBytes(requireNotNull(scheme), child.signed.toByteArray(), child.signature)
    }
}

internal fun declarationScheme(algorithm: String): SecKeyAlgorithm = requireNotNull(
    when (algorithm) {
        "SHA256withRSA" -> kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256
        "SHA256withECDSA" -> kSecKeyAlgorithmECDSASignatureMessageX962SHA256
        else -> error("unsupported certificate key")
    },
)

internal fun CertificateFields.verifyBytes(scheme: SecKeyAlgorithm, payload: ByteArray, signature: ByteString) {
    val data = encoded.toByteArray().toCFData()
    val cert = try { requireNotNull(SecCertificateCreateWithData(null, data)) } finally { CFRelease(data) }
    val public = try { requireNotNull(SecCertificateCopyKey(cert)) } finally { CFRelease(cert) }
    try {
        val message = payload.toCFData()
        try {
            val signed = signature.toByteArray().toCFData()
            try { require(SecKeyVerifySignature(public, scheme, message, signed, null)) }
            finally { CFRelease(signed) }
        } finally { CFRelease(message) }
    } finally { CFRelease(public) }
}
