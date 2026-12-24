package vault.drive

import vault.local.REFUSED_CHARS
import vault.local.fileNameText
import vault.local.inspectionTitle
import vault.local.printedDate

internal const val ROOT_NAME = "Habimetria"
internal const val PHOTOS_NAME = "Fotos"

// The whole path must still open on a computer that keeps the Drive in
// sync, where 260 characters is a common limit.
private const val MAX_ADDRESS_CHARS = 60
private const val MAX_ROOM_CHARS = 40
private const val LOOSE = " .,-"
private val MIME = Regex("[a-z0-9]+/[a-z0-9][a-z0-9.+-]*")

internal fun propertyFolderName(address: String): String = shortText(address, MAX_ADDRESS_CHARS).ifEmpty { "Imóvel" }

// Vistoria de entrada - 2026-12-23
internal fun inspectionFolderName(kind: String, sealedAtDevice: String): String =
    listOf(inspectionTitle(kind), printedDate(sealedAtDevice)).filter { it.isNotEmpty() }.joinToString(" - ")

internal fun roomFolderName(position: Int, rooms: Int, label: String): String =
    numbered(position, rooms, shortText(label, MAX_ROOM_CHARS).ifEmpty { "Ambiente" })

internal fun photoFileName(position: Int, photos: Int, label: String, mime: String): String =
    "${numbered(position, photos, fileNameText(label))}.${photoExtension(mime)}"

// Same width for all, so every program lists them in the right order.
private fun numbered(position: Int, count: Int, name: String): String =
    position.toString().padStart(maxOf(2, count.toString().length), '0') + " " + name

private fun photoExtension(mime: String): String = when (val type = mime.lowercase().substringAfter('/')) {
    "jpeg", "jpg" -> "jpg"
    "octet-stream" -> "bin"
    else -> type.filter { it in 'a'..'z' || it in '0'..'9' }.ifEmpty { "bin" }
}

// A photo imported from the retired upload queue may carry any text here,
// and a request with a broken type would never leave the phone.
internal fun photoMime(raw: String): String = raw.lowercase().takeIf(MIME::matches) ?: "application/octet-stream"

// Commas stay, unlike in a shared file, because an address reads better.
private fun shortText(raw: String, limit: Int): String {
    var text = fileNameText(raw.replace('—', '-'), REFUSED_CHARS).trim { it in LOOSE }
    // Never leave half of a surrogate pair or a loose separator behind.
    while (text.length > limit) text = text.dropLast(1).trimEnd { it.isHighSurrogate() || it in LOOSE }
    return text
}
