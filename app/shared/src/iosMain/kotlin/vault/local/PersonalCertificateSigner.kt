@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import kotlinx.cinterop.*
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.CoreFoundation.*
import platform.Foundation.CFBridgingRetain
import platform.Security.*

actual fun personalCertificateSigner(): PersonalCertificateSigner? = IosCertificateSigner

private object IosCertificateSigner : PersonalCertificateSigner {
    override fun inspect(path: String, password: CharArray): CertificateIdentity =
        useIdentity(path, password) { _, chain -> chain.first().identity() }

    override fun sign(path: String, password: CharArray, payload: ByteArray): CertificateProof =
        useIdentity(path, password) { key, chain ->
            val algorithm = chain.first().declarationAlgorithm()
            val message = payload.toCFData()
            val signature = try {
                val value = requireNotNull(SecKeyCreateSignature(key, declarationScheme(algorithm), message, null))
                try { value.toByteArray().toByteString().hex() } finally { CFRelease(value) }
            } finally { CFRelease(message) }
            val proof = CertificateProof(chain.map { it.encoded.hex() }, algorithm, signature)
            require(verify(proof, payload) != null) { "certificate private key mismatch" }
            proof
        }

    override fun verify(proof: CertificateProof, payload: ByteArray): CertificateIdentity? = runCatching {
        require(proof.chain.size in 1..8 && proof.signature.length in 2..2048)
        val chain = proof.chain.map { hex ->
            require(hex.length in 2..32768)
            CertificateFields(hex.decodeHex())
        }
        checkCertificateChain(chain)
        val leaf = chain.first()
        require(proof.algorithm == leaf.declarationAlgorithm())
        leaf.verifyBytes(declarationScheme(proof.algorithm), payload, proof.signature.decodeHex())
        leaf.identity()
    }.getOrNull()
}

// Import into memory for this operation. No SecItemAdd, export of private
// material, saved password, issuer enrollment or external trust evaluation.
private fun <T> useIdentity(
    path: String,
    password: CharArray,
    action: (SecKeyRef, List<CertificateFields>) -> T,
): T {
    try {
        val fs = FileSystem.SYSTEM
        val file = path.toPath()
        val meta = fs.metadata(file)
        require(meta.isRegularFile && meta.symlinkTarget == null && meta.size in 1L..1_048_576L) { "invalid A1 file size" }
        val bytes = fs.read(file) { readByteArray(requireNotNull(meta.size)) }
        val data = try { bytes.toCFData() } finally { bytes.fill(0) }
        try {
            val secret = requireNotNull(CFBridgingRetain(password.concatToString()))
            val options = try { cfDictionary(kSecImportExportPassphrase to secret) } finally { CFRelease(secret) }
            try {
                return memScoped {
                    val items = alloc<CFArrayRefVar>()
                    items.value = null
                    val status = SecPKCS12Import(data, options, items.ptr)
                    try {
                        require(status == errSecSuccess) { "A1 file or password invalid" }
                        val result = requireNotNull(items.value)
                        require(CFArrayGetCount(result) == 1L) { "select a PKCS12 with exactly one private key" }
                        val item: CFDictionaryRef = requireNotNull(CFArrayGetValueAtIndex(result, 0)).reinterpret()
                        val identity: SecIdentityRef = requireNotNull(CFDictionaryGetValue(item, kSecImportItemIdentity)).reinterpret()
                        val entries: CFArrayRef = requireNotNull(CFDictionaryGetValue(item, kSecImportItemCertChain)).reinterpret()
                        val chain = readCertificates(entries)
                        val key = alloc<SecKeyRefVar>()
                        require(SecIdentityCopyPrivateKey(identity, key.ptr) == errSecSuccess) { "private key unavailable" }
                        val privateKey = requireNotNull(key.value)
                        try { action(privateKey, chain) } finally { CFRelease(privateKey) }
                    } finally { items.value?.let { CFRelease(it) } }
                }
            } finally { CFRelease(options) }
        } finally { CFRelease(data) }
    } finally { password.fill('\u0000') }
}

private fun readCertificates(entries: CFArrayRef): List<CertificateFields> {
    val count = CFArrayGetCount(entries)
    require(count in 1L..8L)
    val chain = List(count.toInt()) { index ->
        val cert: SecCertificateRef = requireNotNull(CFArrayGetValueAtIndex(entries, index.toLong())).reinterpret()
        val data = requireNotNull(SecCertificateCopyData(cert))
        try { CertificateFields(data.toByteArray().toByteString()) } finally { CFRelease(data) }
    }
    checkCertificateChain(chain)
    val identity = chain.first().identity()
    require(certificateDeviceValidity(identity.validFrom, identity.validUntil) == (false to false)) {
        "certificate outside device validity period"
    }
    return chain
}
