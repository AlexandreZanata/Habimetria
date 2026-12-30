@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import kotlinx.cinterop.*
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.CoreFoundation.*
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSNumber
import platform.Foundation.NSUUID
import platform.Security.*
import kotlin.native.ref.createCleaner

private val installationLock = blockingLock()

actual fun platformSigner(filesDir: String): InstallationSigner =
    installationLock.hold { IosInstallationSigner(installationTag(filesDir)) }

private const val KEY_TAG = "vault-seal-1"

// A Keychain item can survive an uninstall. Keep only its non-secret
// lookup tag in the backup-excluded app root, outside the erasable vault.
private fun installationTag(filesDir: String): String {
    val fs = FileSystem.SYSTEM
    val root = filesDir.toPath()
    val marker = root / "seal-installation"
    if (fs.exists(marker)) {
        require(fs.metadata(marker).size in 1L..64L) { "invalid seal installation" }
        return fs.read(marker) { readUtf8() }.also {
            require(it == KEY_TAG || it.matches(Regex("$KEY_TAG-[A-Fa-f0-9-]{36}"))) { "invalid seal installation" }
        }
    }
    fs.createDirectories(root)
    // Earlier builds kept a fixed tag. Preserve it only with local keys.
    val legacy = fs.listOrNull(root / "vault" / "public_keys").orEmpty().any { it.name.endsWith(".hex") }
    val tag = if (legacy) KEY_TAG else "$KEY_TAG-${NSUUID.UUID().UUIDString}"
    val tmp = root / "seal-installation.tmp"
    fs.write(tmp) { writeUtf8(tag) }
    fs.atomicMove(tmp, marker)
    return tag
}

private class IosInstallationSigner(private val keyTag: String) : InstallationSigner {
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
        val tag = keyTag.encodeToByteArray().toCFData()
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
        val tag = keyTag.encodeToByteArray().toCFData()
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
