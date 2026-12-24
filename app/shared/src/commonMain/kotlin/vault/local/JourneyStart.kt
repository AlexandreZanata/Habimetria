package vault.local

import vault.local.db.LocalInspection
import vault.local.db.LocalProperty
import vault.local.db.LocalTenancy
import vault.local.db.VaultDatabase

sealed interface PropertyChoice {
    data class Existing(val propertyId: String) : PropertyChoice
    data class New(val address: AddressParts, val nickname: String = "") : PropertyChoice
}

// Every answer of the first step. `exit` here is the standalone one, for a
// user whose entry is not in this app; a linked exit uses openOrStartExit.
data class JourneyStartRequest(
    val property: PropertyChoice,
    val kind: String,
    val roomLabels: List<String>,
    val city: String = "",
    val state: String = "",
)

data class StartedJourney(val propertyId: String, val inspectionId: String)

private val JOURNEY_KINDS = setOf(KIND_ENTRY, KIND_EXIT, KIND_TECHNICAL)

// Nothing is written before the last answer: Property, Tenancy, Inspection,
// Rooms and known report data then commit in one transaction or not at all.
class JourneyStarter(private val db: VaultDatabase, private val profiles: AuthorProfileStore) {
    private val guard = LocalWriteGuard(db)
    private val exits = LinkedExits(db)
    private val reports = ReportDetailsRepository(db)

    suspend fun start(request: JourneyStartRequest): StartedJourney = localWrite {
        val kind = request.kind
        if (kind !in JOURNEY_KINDS) throw LocalValidationException("unsupported inspection kind")
        val labels = distinctLabels(request.roomLabels.map(guard::validLabel))
        val property = when (val choice = request.property) {
            is PropertyChoice.Existing -> activeProperty(db, choice.propertyId)
            is PropertyChoice.New -> newProperty(choice.address, choice.nickname)
        }
        val now = deviceNowIso()
        val tenancy = if (kind == KIND_TECHNICAL) null else LocalTenancy(newLocalId("ten"), property.id, "entry", now)
        val inspection = LocalInspection(newLocalId("ins"), tenancy?.id, kind, STATUS_DRAFT, now, null, property.id)
        val details = initialReportDetails(kind, profiles.load(), latestDetails(property.id), entry = null,
            city = request.city, state = request.state, inspectionDate = deviceLocalDate(now))
        db.journeyCreationDao().create(
            property = property.takeIf { request.property is PropertyChoice.New },
            tenancy = tenancy,
            inspection = inspection,
            rooms = labels.mapIndexed { index, label -> draftRoom(inspection.id, label, index) },
            details = initialDetailsRow(inspection.id, kind, details),
        )
        return@localWrite StartedJourney(property.id, inspection.id)
    }

    // The active Property behind an address typed again, so the caller can
    // ask before creating a second registration of it. Never decides alone.
    suspend fun matchingProperty(address: AddressParts): LocalProperty? =
        db.propertyDao().listAll().firstOrNull { !it.archived && sameAddress(it, address) }

    // Repeating the tap, or coming back later, opens the same draft: one
    // Tenancy owns one exit.
    suspend fun openOrStartExit(tenancyId: String): LocalInspection = localWrite {
        exits.existing(tenancyId)?.let { exit ->
            if (exit.status != STATUS_DRAFT) throw LocalValidationException("exit already sealed")
            return@localWrite exit
        }
        val draft = exits.draftFor(tenancyId)
        val exit = draft.inspection
        val details = initialReportDetails(exit.kind, profiles.load(), latestDetails(requireNotNull(exit.propertyId)),
            entry = reports.get(draft.entry.id), city = "", state = "", inspectionDate = deviceLocalDate(exit.createdAtDevice))
        db.journeyCreationDao().create(null, null, exit, draft.rooms, initialDetailsRow(exit.id, exit.kind, details))
        return@localWrite exit
    }

    private suspend fun latestDetails(propertyId: String): ReportDetails? =
        db.inspectionDao().listForProperty(propertyId, 1).firstOrNull()?.let { reports.get(it.id) }
}
