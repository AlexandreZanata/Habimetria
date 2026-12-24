package vault.local

import vault.findings.AppLocale
import vault.findings.FindingPreset
import vault.findings.label
import vault.local.db.LocalEvidence

// Photos brought from the queue of an older app version.
internal const val ORIGIN_IMPORTED = "migrated-queue"
private val foundationDate = Regex("""(\d{4}-\d{2}-\d{2}) (\d{2}:\d{2}:\d{2}) \+0000""")

// What the device informed about one photo, in words. Stored codes and ISO
// values stay in the Manifest.
internal fun LocalEvidence.reportClaimLines(hasFindings: Boolean): String = buildList {
    add("Categoria da foto: ${reportShotLabel(shotCategory, hasFindings)}")
    val zone = deviceUtcOffsetMinutes?.let(::utcOffsetText) ?: "fuso do dispositivo não registrado"
    val time = "${deviceTimeText(capturedAtDevice, deviceUtcOffsetMinutes)} ($zone)"
    add(if (origin == ORIGIN_IMPORTED) "Foto trazida de uma versão anterior do aplicativo em $time · hora da captura não registrada"
        else "Captura: $time · hora informada pelo dispositivo")
    if (displayRotation != 0) add("Foto girada $displayRotation° para leitura. O arquivo original não mudou.")
    if (latitude == null || longitude == null) add(absentLocationText(locationStatus)) else addAll(locationLines(latitude, longitude))
    if (exifLatitude != null && exifLongitude != null) {
        add("Localização gravada no arquivo da foto (EXIF): ${canonicalDouble(exifLatitude)}, ${canonicalDouble(exifLongitude)}")
        if (latitude != null && longitude != null && exifDisagrees(latitude, longitude, ExifGps(exifLatitude, exifLongitude))) {
            add("As duas localizações diferem em mais de 100 m.")
        }
    }
}.joinToString("\n")

private fun LocalEvidence.locationLines(latitude: Double, longitude: Double): List<String> = listOf(
    "Localização informada pelo dispositivo (WGS84): ${canonicalDouble(latitude)}, ${canonicalDouble(longitude)} · " +
        (accuracyM?.let { "precisão estimada de ${metersText(it)}" } ?: "precisão não informada") +
        if (locationStatus == "APPROXIMATE") " (aproximada)" else "",
    "Leitura da localização: " + listOfNotNull(
        fixTimeDevice?.let { deviceTimeText(it, deviceUtcOffsetMinutes) },
        fixAgeMs?.let { "${ageText(it)} antes da foto" + if (it > STALE_FIX_AGE_MS) " (leitura antiga)" else "" }
            ?: "tempo até a foto não informado",
        when (accuracyLevel) {
            "fine", "full" -> "permissão precisa"
            "coarse", "reduced" -> "permissão aproximada"
            else -> "permissão não informada"
        },
        provider?.let { "fonte: ${providerText(it)}" },
    ).joinToString(" · "),
    when {
        isMocked || mockSignal == "MOCKED" -> "O dispositivo marcou esta leitura como simulada. A marcação não avalia a foto nem quem a fez."
        mockSignal == "NOT_INDICATED" -> "O dispositivo não marcou esta leitura como simulada. Isso não confirma a localização."
        else -> "O dispositivo não informa se a leitura é simulada."
    },
)

internal fun absentLocationText(status: String): String = when (status) {
    "DENIED" -> "Localização não permitida"
    "DISABLED" -> "Localização desativada no dispositivo"
    else -> "Localização não disponível"
}

// Decimal comma, as people read it; coordinates keep the point so they can
// be pasted into a map.
internal fun metersText(meters: Float): String = "${canonicalFloat(meters).replace('.', ',')} m"

private fun providerText(provider: String): String = when (provider) {
    "gps" -> "GPS"
    "network" -> "rede"
    "fused" -> "fontes combinadas"
    "core-location" -> "serviço de localização do iOS"
    else -> "outra fonte do sistema"
}

private fun ageText(ms: Long): String {
    val seconds = ms / 1000
    return when {
        seconds < 120 -> "$seconds s"
        seconds < 2 * 3600 -> "${seconds / 60} min"
        seconds < 48 * 3600 -> "${seconds / 3600} h"
        else -> "${seconds / 86_400} dias"
    }
}

// Wall clock of the device when its offset was recorded, otherwise UTC and
// said so. Unreadable values are shown as stored.
internal fun deviceTimeText(value: String, offsetMinutes: Int?): String {
    val iso = foundationDate.matchEntire(value)?.destructured?.let { (day, time) -> "${day}T${time}Z" } ?: value
    val printed = formatDeviceTime(iso, offsetMinutes ?: 0) ?: return value
    return if (offsetMinutes == null) "$printed UTC" else printed
}

// -240 to UTC-4, 330 to UTC+5:30.
internal fun utcOffsetText(minutes: Int): String {
    if (minutes == 0) return "UTC"
    val size = if (minutes < 0) -minutes else minutes
    val rest = if (size % 60 == 0) "" else ":" + (size % 60).toString().padStart(2, '0')
    return "UTC${if (minutes < 0) "-" else "+"}${size / 60}$rest"
}

// The only source of shot names in the Report. A photo without a category is
// either the close-up of a Finding or a free photo of the Room.
internal fun reportShotLabel(category: String?, hasFindings: Boolean): String =
    ShotCategory.parse(category)?.let(::shotCategoryLabel)
        ?: if (hasFindings) "Detalhe do problema" else "Foto do ambiente"

internal fun shotCategoryLabel(category: ShotCategory): String = when (category) {
    ShotCategory.OVERVIEW -> "Visão geral"
    ShotCategory.WALLS -> "Paredes"
    ShotCategory.OPENINGS -> "Portas e janelas"
    ShotCategory.FLOOR -> "Piso"
    ShotCategory.CEILING -> "Teto"
}

// Manifests before v4 carry no names, and a type deleted before the seal
// froze its own code. A raw code is never printed.
internal fun reportProblemLabel(code: String, frozen: String?): String =
    frozen?.takeIf { it.isNotBlank() && it != code }
        ?: FindingPreset.entries.firstOrNull { it.name == code }?.label(AppLocale.PT)
        ?: UNNAMED_PROBLEM_LABEL
