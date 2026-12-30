@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import kotlinx.cinterop.*
import platform.CoreFoundation.*
import platform.Foundation.CFBridgingRetain
import platform.Foundation.CFBridgingRelease
import platform.Foundation.NSNumber
import platform.Security.*
import kotlin.native.ref.createCleaner

actual fun platformSigner(filesDir: String): InstallationSigner = IosInstallationSigner()

private const val KEY_TAG = "vault-seal-1"

class IosInstallationSigner : InstallationSigner {
    private val privateKey = findKey() ?: createKey(enclave = true) ?: createKey(enclave = false)
        ?: throw LocalStoreException("installation key creation failed")

    @OptIn(kotlin.experimental.ExperimentalNativeApi::class)
    private val cleanup = createCleaner(privateKey) { CFRelease(it) }

    // Inspect the stored key too. A restart must not turn a hardware key
    // into a validation-only one in the next Report.
    override val hardwareBacked: Boolean = isEnclaveKey(privateKey)
    override val validationOnly: Boolean get() = !hardwareBacked
    override val keyId: String by lazy { keyFingerprint(publicKeyUncompressed()) }

    override fun publicKeyUncompressed(): ByteArray {
        val public = SecKeyCopyPublicKey(privateKey) ?: throw LocalStoreException("no public key")
        try {
            val exported = SecKeyCopyExternalRepresentation(public, null)
                ?: throw LocalStoreException("public export failed")
            try {
                return exported.toByteArray().also {
                    require(it.size == 65 && it[0] == 0x04.toByte()) { "unexpected key encoding" }
                }
            } finally { CFRelease(exported) }
        } finally { CFRelease(public) }
    }

    // Security returns X9.62 DER. The Manifest and receipt always carry
    // the same fixed-width R||S representation as Android and the verifier.
    override fun sign(bytes: ByteArray): ByteArray {
        val data = bytes.toCFData()
        try {
            val signed = SecKeyCreateSignature(privateKey, kSecKeyAlgorithmECDSASignatureMessageX962SHA256, data, null)
                ?: throw LocalStoreException("sign failed")
            try { return derToRaw(signed.toByteArray()) } finally { CFRelease(signed) }
        } finally { CFRelease(data) }
    }

    override fun verify(publicKeyUncompressed: ByteArray, bytes: ByteArray, signature: ByteArray): Boolean {
        if (signature.size != 64 || bytes.isEmpty()) return false
        return try {
            keyFingerprint(publicKeyUncompressed)
            val public = importPublic(publicKeyUncompressed) ?: return false
            try {
                val data = bytes.toCFData()
                try {
                    val sig = rawToDer(signature).toCFData()
                    try {
                        SecKeyVerifySignature(public, kSecKeyAlgorithmECDSASignatureMessageX962SHA256, data, sig, null)
                    } finally { CFRelease(sig) }
                } finally { CFRelease(data) }
            } finally { CFRelease(public) }
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun findKey(): SecKeyRef? = memScoped {
        val tag = KEY_TAG.encodeToByteArray().toCFData()
        try {
            val query = cfDictionary(
                kSecClass to kSecClassKey,
                kSecAttrApplicationTag to tag,
                kSecAttrKeyClass to kSecAttrKeyClassPrivate,
                kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom,
                kSecReturnRef to kCFBooleanTrue,
                kSecMatchLimit to kSecMatchLimitOne,
            )
            try {
                val result = alloc<CFTypeRefVar>()
                when (val status = SecItemCopyMatching(query, result.ptr)) {
                    errSecSuccess -> requireNotNull(result.value).reinterpret()
                    errSecItemNotFound -> null
                    else -> throw LocalStoreException("installation key unavailable: $status")
                }
            } finally { CFRelease(query) }
        } finally { CFRelease(tag) }
    }

    private fun isEnclaveKey(key: SecKeyRef): Boolean {
        val attrs = SecKeyCopyAttributes(key) ?: throw LocalStoreException("cannot inspect installation key")
        try {
            val token = CFDictionaryGetValue(attrs, kSecAttrTokenID) ?: return false
            return CFBridgingRelease(CFRetain(token)) == CFBridgingRelease(CFRetain(kSecAttrTokenIDSecureEnclave))
        } finally { CFRelease(attrs) }
    }

    private fun createKey(enclave: Boolean): SecKeyRef? {
        val access = if (enclave) SecAccessControlCreateWithFlags(
            kCFAllocatorDefault, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
            kSecAccessControlPrivateKeyUsage, null,
        ) ?: return null else null
        val tag = KEY_TAG.encodeToByteArray().toCFData()
        val keySize = requireNotNull(CFBridgingRetain(NSNumber(int = 256)))
        try {
            val privateAttrs = cfDictionary(
                kSecAttrIsPermanent to kCFBooleanTrue,
                kSecAttrApplicationTag to tag,
                if (access == null) kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
                else kSecAttrAccessControl to access,
            )
            try {
                val pairs = mutableListOf(
                    kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom,
                    kSecAttrKeySizeInBits to keySize,
                    kSecPrivateKeyAttrs to privateAttrs,
                )
                if (enclave) pairs.add(kSecAttrTokenID to kSecAttrTokenIDSecureEnclave)
                val attrs = cfDictionary(*pairs.toTypedArray())
                try { return SecKeyCreateRandomKey(attrs, null) } finally { CFRelease(attrs) }
            } finally { CFRelease(privateAttrs) }
        } finally {
            CFRelease(keySize)
            CFRelease(tag)
            access?.let { CFRelease(it) }
        }
    }

    private fun importPublic(uncompressed: ByteArray): SecKeyRef? {
        val attrs = cfDictionary(
            kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom,
            kSecAttrKeyClass to kSecAttrKeyClassPublic,
        )
        try {
            val data = uncompressed.toCFData()
            try { return SecKeyCreateWithData(data, attrs, null) } finally { CFRelease(data) }
        } finally { CFRelease(attrs) }
    }
}
