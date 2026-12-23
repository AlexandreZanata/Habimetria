package vault.ui.photos

import vault.local.LocationStatus
import vault.local.STALE_FIX_AGE_MS
import vault.local.db.LocalEvidence
import vault.local.formatDeviceTime
import kotlin.math.roundToInt

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS

// What the phone informed about one photo, in words. Nothing here is
// verified by anyone, and the sentences say so.
internal object PhotoDetailsStrings {
    fun lines(photo: LocalEvidence, deviceOffsetMinutes: Int): List<String> = buildList {
        val time = formatDeviceTime(photo.capturedAtDevice, photo.deviceUtcOffsetMinutes ?: deviceOffsetMinutes)
        add(if (time == null) "O horário desta foto não está disponível." else "Tirada em $time, hora informada pelo celular.")
        add(locationSentence(photo))
        val age = photo.fixAgeMs
        if (photo.hasPosition() && age != null && age > STALE_FIX_AGE_MS) {
            add("O celular leu essa posição ${ageText(age)} antes da foto.")
        }
        if (photo.hasPosition() && (photo.isMocked || photo.mockSignal == "MOCKED")) {
            add("O celular marcou essa posição como simulada.")
        }
        if (photo.displayRotation != 0) add("A foto foi girada só para leitura. O arquivo original não mudou.")
    }

    private fun LocalEvidence.hasPosition() = latitude != null && longitude != null

    private fun locationSentence(photo: LocalEvidence): String {
        if (photo.hasPosition()) {
            val kind = if (photo.locationStatus == LocationStatus.APPROXIMATE.name) "aproximada " else ""
            val precision = photo.accuracyM?.let { ", com margem de cerca de ${it.roundToInt().coerceAtLeast(1)} m" }.orEmpty()
            return "Localização ${kind}informada pelo celular$precision."
        }
        return when (photo.locationStatus) {
            LocationStatus.DENIED.name -> "Sem localização: o aplicativo não tem permissão para ler."
            LocationStatus.DISABLED.name -> "Sem localização: ela estava desligada no celular."
            else -> "Sem localização: o celular não informou."
        }
    }

    private fun ageText(ms: Long): String = when {
        ms < 2 * MINUTE_MS -> "${ms / 1000} segundos"
        ms < 2 * HOUR_MS -> "${ms / MINUTE_MS} minutos"
        else -> "${ms / HOUR_MS} horas"
    }
}
