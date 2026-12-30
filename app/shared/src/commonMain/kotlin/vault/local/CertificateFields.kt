package vault.local

import okio.ByteString
import kotlin.time.Instant

// Read the fields needed by iOS that Security does not expose on every
// supported OS. This never decides whether a signature is valid. Security
// parses the same certificate and checks the exact signed bytes.
internal class CertificateFields(val encoded: ByteString) {
    private val certificate = encoded.sequence().also { require(it.size == 3) }
    val signed = certificate.first().encoded
    val signature = certificate.last().bits()
    val signatureOid = certificate[1].sequence().first().oid()
    private val body = certificate.first().sequence().dropWhile { it.tag == 0xa0 }
    private val validity = body[3].sequence()
    val issuer = body[2].encoded
    val subject = body[4].encoded
    private val publicKey = body[5].sequence()
    private val extensions = mutableMapOf<String, ByteString>()

    init {
        require(body[1].encoded == certificate[1].encoded)
        for (wrapper in body.drop(6).filter { it.tag == 0xa3 }) {
            for (extension in wrapper.content.sequence()) {
                val fields = extension.sequence()
                require(fields.size in 2..3)
                val id = fields.first().oid()
                require(extensions.put(id, fields.last().value(4)) == null)
            }
        }
    }

    private val authority = extensions["551d13"]?.sequence()?.firstOrNull()?.let {
        it.value(1).hex() == "ff"
    } ?: false
    private val usage = extensions["551d0f"]?.element()?.let {
        require(it.tag == 3 && it.content.size >= 2)
        it.content[1].toInt()
    }

    fun requireIssuerOf(child: CertificateFields) {
        require(authority && subject == child.issuer && (usage == null || usage and 4 != 0))
    }

    fun declarationAlgorithm(): String {
        require(!authority && (usage == null || usage and 128 != 0)) { "end-entity certificate required" }
        val params = publicKey.first().sequence()
        return when (params.first().oid()) {
            "2a864886f70d010101" -> {
                val modulus = publicKey[1].bits().sequence().first().value(2)
                val first = modulus[0].toInt()
                require(first >= 0)
                val offset = if (first == 0) 1 else 0
                val bits = (modulus.size - offset - 1) * 8 + 32 -
                    (modulus[offset].toInt() and 255).countLeadingZeroBits()
                require(bits in 2048..8192) { "RSA key too weak or too large" }
                "SHA256withRSA"
            }
            "2a8648ce3d0201" -> {
                require(params[1].oid() == "2a8648ce3d030107") { "only P-256 supported" }
                "SHA256withECDSA"
            }
            else -> error("unsupported certificate key")
        }
    }

    fun identity() = CertificateIdentity(
        name(subject), name(issuer), encoded.sha256().hex(), body[0].value(2).hex().trimStart('0').ifEmpty { "0" },
        time(validity.first()), time(validity.last()),
    )

    private fun time(field: Field): String {
        val date = field.content.utf8()
        require(date.last() == 'Z')
        val full = when (field.tag) {
            23 -> (if (date.take(2).toInt() >= 50) "19" else "20") + date
            24 -> date
            else -> error("invalid date")
        }
        require(full.length == 15)
        return Instant.parse(full.take(4) + "-" + full.substring(4, 6) + "-" + full.substring(6, 8) +
            "T" + full.substring(8, 10) + ":" + full.substring(10, 12) + ":" + full.substring(12)).toString()
    }

    private fun name(encoded: ByteString) = encoded.sequence().asReversed().joinToString(",") { rdn ->
        elements(rdn.value(49)).joinToString("+") { attribute ->
            val fields = attribute.sequence()
            val id = fields.first().oid()
            val label = when (id) {
                "550403" -> "CN"
                "550406" -> "C"
                "550407" -> "L"
                "550408" -> "ST"
                "55040a" -> "O"
                "55040b" -> "OU"
                else -> id
            }
            val value = fields.last().content.utf8()
            label + "=" + value.replace("\\", "\\\\").replace(",", "\\,").replace("+", "\\+")
        }
    }
}

private class Field(val tag: Int, val encoded: ByteString, val content: ByteString) {
    fun value(expected: Int) = content.also { require(tag == expected) }
    fun sequence() = elements(value(48))
    fun oid() = value(6).hex()
    fun bits(): ByteString {
        require(value(3)[0] == 0.toByte())
        return content.substring(1)
    }
}

private fun ByteString.element() = elements(this).single()
private fun ByteString.sequence() = element().sequence()

// Only definite lengths. Each certificate is at most 16 KiB and the reader
// descends only the fixed paths above, never recursively through input.
private fun elements(bytes: ByteString): List<Field> = buildList {
    require(bytes.size <= 16_384)
    var offset = 0
    fun next(): Int {
        require(offset < bytes.size)
        return bytes[offset++].toInt() and 255
    }
    while (offset < bytes.size) {
        val start = offset
        val tag = next()
        val length = when (val first = next()) {
            in 0..127 -> first
            129 -> next().also { require(it >= 128) }
            130 -> (next() * 256 + next()).also { require(it >= 256) }
            else -> error("invalid certificate length")
        }
        val end = offset + length
        require(end <= bytes.size)
        add(Field(tag, bytes.substring(start, end), bytes.substring(offset, end)))
        offset = end
    }
}
