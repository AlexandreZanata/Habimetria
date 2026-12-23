package vault.ui.start

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

private const val SEPARATOR = ","
private const val FIXED = 10

// Survives rotation and process death as plain text: ten fixed positions
// followed by the Rooms.
internal val StartAnswersSaver: Saver<StartAnswers, Any> =
    listSaver(save = { it.toSaved() }, restore = { startAnswersFrom(it) })

internal fun StartAnswers.toSaved(): List<String> = listOf(
    trail.joinToString(SEPARATOR) { it.name },
    kind.orEmpty(),
    propertyId.orEmpty(),
    address.street, address.number, address.complement, address.neighborhood, address.city, address.state,
    address.checked.joinToString(SEPARATOR) { it.name },
) + rooms

internal fun startAnswersFrom(saved: List<String>): StartAnswers {
    if (saved.size < FIXED) return StartAnswers()
    val trail = saved[0].split(SEPARATOR).mapNotNull { name -> StartStep.entries.firstOrNull { it.name == name } }
    val checked = saved[9].split(SEPARATOR).mapNotNull { name -> AddressField.entries.firstOrNull { it.name == name } }
    return StartAnswers(
        trail = trail.ifEmpty { listOf(StartStep.KIND) },
        kind = saved[1].ifEmpty { null },
        propertyId = saved[2].ifEmpty { null },
        address = AddressForm(saved[3], saved[4], saved[5], saved[6], saved[7], saved[8], checked.toSet()),
        rooms = saved.drop(FIXED),
    )
}
