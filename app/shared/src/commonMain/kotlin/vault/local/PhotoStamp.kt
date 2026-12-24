package vault.local

import vault.local.db.LocalEvidence

// Short on-photo location stamp drawn over the photo rect (bottom-right)
// in the Report PDF: device capture time, reported place and device
// coordinates, in the words of the claims below the photo. Presentation of
// frozen snapshot data only: originals and derivatives never change and no
// new sealed field is introduced. Missing GPS stays explicit; the reported
// address is a user-supplied place, never a GPS-certified fact. An imported
// photo only knows when it was imported, so no time is stamped.
internal fun photoStampLines(evidence: LocalEvidence, address: String): List<String> = buildList {
    if (evidence.origin != ORIGIN_IMPORTED) {
        add("${deviceTimeText(evidence.capturedAtDevice, evidence.deviceUtcOffsetMinutes)} (dispositivo)")
    }
    val place = address.trim()
    if (place.isNotEmpty()) add(place)
    if (evidence.latitude == null || evidence.longitude == null) {
        add(absentLocationText(evidence.locationStatus))
    } else {
        val accuracy = evidence.accuracyM?.let { " · ±${metersText(it)}" } ?: ""
        val approximate = if (evidence.locationStatus == "APPROXIMATE") " (aproximada)" else ""
        add("${canonicalDouble(evidence.latitude)}, ${canonicalDouble(evidence.longitude)}$accuracy$approximate")
    }
}

// Wraps stamp lines to the photo width so the overlay never spills past
// the rect. Every character is preserved; wrapping only adds line breaks.
internal fun wrapStampLines(
    lines: List<String>,
    maxWidth: Double,
    measure: (String, TextKind, Double) -> List<String>,
): List<String> = lines.filter { it.isNotBlank() }
    .flatMap { measure(it, TextKind.SMALL, maxWidth) }
    .filter { it.isNotEmpty() }
