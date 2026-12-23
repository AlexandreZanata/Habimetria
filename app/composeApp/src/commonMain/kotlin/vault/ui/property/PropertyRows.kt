package vault.ui.property

import vault.local.InspectionOverview
import vault.local.LocalSession
import vault.local.STATUS_SEALED
import vault.local.db.LocalInspection
import vault.local.db.LocalProperty
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate

// One Property of the list and what exists for it, already in words.
internal data class PropertyRow(val property: LocalProperty, val status: List<String>)

private const val PAGE = 200

// Two listings joined in memory, so more Properties never mean more
// queries for each of them.
internal suspend fun loadPropertyRows(session: LocalSession): List<PropertyRow> {
    val properties = session.repository.listProperties()
    val inspections = mutableListOf<InspectionOverview>()
    do {
        val page = session.overviews.inspectionOverviews(limit = PAGE, offset = inspections.size)
        inspections += page
    } while (page.size == PAGE)
    val byProperty = inspections.groupBy({ it.propertyId }, { it.inspection })
    val offset = deviceUtcOffsetMinutes()
    return properties.map { PropertyRow(it, propertyStatus(byProperty[it.id].orEmpty(), offset)) }
}

// What is unfinished comes first, then the latest conclusion.
internal fun propertyStatus(inspections: List<LocalInspection>, offsetMinutes: Int): List<String> {
    if (inspections.isEmpty()) return listOf(PropertyStrings.noInspections)
    val (concluded, drafts) = inspections.partition { it.status == STATUS_SEALED }
    val latest = concluded.maxByOrNull { it.sealedAtDevice ?: it.createdAtDevice }
    return listOfNotNull(
        when (drafts.size) {
            0 -> null
            1 -> PropertyStrings.inProgress(drafts.single().kind)
            else -> PropertyStrings.inProgress(drafts.size)
        },
        latest?.let { PropertyStrings.concluded(it.kind, formatDeviceDate(it.sealedAtDevice, offsetMinutes)) },
    )
}
