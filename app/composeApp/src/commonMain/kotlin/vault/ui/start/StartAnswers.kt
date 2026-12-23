package vault.ui.start

import vault.local.JourneyStartRequest
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.KIND_TECHNICAL
import vault.local.PropertyChoice

// The questions of the first step, in the only order they can be asked.
enum class StartStep { KIND, EXIT, PROPERTY, ADDRESS, EARLIER_ENTRY, ROOMS }

// What is already stored on this phone and decides which questions make
// sense. `openEntries` are Properties with a concluded entry and no exit.
data class StartOptions(
    val knownPropertyId: String? = null,
    val hasProperties: Boolean = false,
    val openEntries: Set<String> = emptySet(),
)

// Everything answered so far. Nothing is stored until the last answer, and
// going back keeps what was typed. Each answer counts only on its own
// question, so a second tap never skips the next one.
data class StartAnswers(
    val trail: List<StartStep> = listOf(StartStep.KIND),
    val kind: String? = null,
    // Null while the Property is the one typed in `address`.
    val propertyId: String? = null,
    val address: AddressForm = AddressForm(),
    val rooms: List<String> = emptyList(),
) {
    val step: StartStep get() = trail.last()
    val hasWork: Boolean get() = !address.isBlank || rooms.isNotEmpty()

    fun back(): StartAnswers? = if (trail.size > 1) copy(trail = trail.dropLast(1)) else null

    fun chooseKind(kind: String, options: StartOptions) = on(StartStep.KIND) {
        copy(kind = kind, propertyId = options.knownPropertyId).goTo(
            if (kind == KIND_EXIT) StartStep.EXIT else copy(kind = kind).propertyStep(options),
        )
    }

    // The entry is not on this phone: the exit stands alone.
    fun exitWithoutEntry(options: StartOptions) = on(StartStep.EXIT) {
        // A known Property already showed its entries on this question.
        goTo(if (options.knownPropertyId != null) StartStep.ROOMS else propertyStep(options))
    }

    fun chooseProperty(id: String, options: StartOptions) = on(StartStep.PROPERTY, StartStep.ADDRESS) {
        copy(propertyId = id).goTo(afterProperty(id, options))
    }

    fun otherAddress() = on(StartStep.PROPERTY) { goTo(StartStep.ADDRESS) }

    fun useTypedAddress() = on(StartStep.ADDRESS) { copy(propertyId = null).goTo(StartStep.ROOMS) }

    fun keepSeparate() = on(StartStep.EARLIER_ENTRY) { goTo(StartStep.ROOMS) }

    fun addRoom(label: String): StartAnswers {
        val clean = label.trim()
        return if (roomNameProblem(clean, rooms) == null) copy(rooms = rooms + clean) else this
    }

    fun renameRoom(from: String, to: String): StartAnswers {
        val clean = to.trim()
        if (roomNameProblem(clean, namesExcept(from, rooms)) != null) return this
        return copy(rooms = rooms.map { if (it == from) clean else it })
    }

    fun removeRoom(label: String) = copy(rooms = rooms - label)

    // Null until every question has its answer.
    fun toRequest(): JourneyStartRequest? {
        val kind = kind ?: return null
        if (step != StartStep.ROOMS || rooms.isEmpty()) return null
        if (propertyId != null) return JourneyStartRequest(PropertyChoice.Existing(propertyId), kind, rooms)
        if (address.invalid().isNotEmpty()) return null
        return JourneyStartRequest(PropertyChoice.New(address.parts()), kind, rooms, address.city.trim(), address.state)
    }

    private fun propertyStep(options: StartOptions): StartStep = when {
        options.knownPropertyId != null -> afterProperty(options.knownPropertyId, options)
        options.hasProperties -> StartStep.PROPERTY
        else -> StartStep.ADDRESS
    }

    private fun afterProperty(id: String, options: StartOptions): StartStep =
        if (kind != KIND_TECHNICAL && id in options.openEntries) StartStep.EARLIER_ENTRY else StartStep.ROOMS

    private fun goTo(next: StartStep) = copy(trail = trail + next)

    private inline fun on(vararg steps: StartStep, change: StartAnswers.() -> StartAnswers): StartAnswers =
        if (step in steps) change() else this
}

internal val startKinds = listOf(KIND_ENTRY, KIND_EXIT, KIND_TECHNICAL)
