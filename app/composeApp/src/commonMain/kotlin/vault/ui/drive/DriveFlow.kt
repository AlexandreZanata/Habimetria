package vault.ui.drive

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import vault.drive.DriveConnection
import vault.local.newLocalId

internal enum class DriveIntent {
    SAVE,
    // The PDF is already there.
    ADD_PHOTOS,
    // The permission was lost halfway; what to send was already chosen.
    RECONNECT,
}

internal enum class DriveStep {
    EXPLAINING,
    WAITING_GOOGLE,
    // The process ended while Google's screen was open.
    INTERRUPTED,
    CONNECTED,
}

// What the user asked for and how far it got. It is kept in the saved state
// of the screen, so nothing has to be started over after Google's screen.
internal data class DriveFlow(val id: String, val intent: DriveIntent, val step: DriveStep)

// A lost permission is always asked for again, whatever is stored here.
internal fun startDriveFlow(intent: DriveIntent, connected: Boolean, id: String = newLocalId("drive")): DriveFlow =
    DriveFlow(id, intent, if (connected && intent != DriveIntent.RECONNECT) DriveStep.CONNECTED else DriveStep.EXPLAINING)

// The step that fits what is known now. `request` is the last one made by
// this process, possibly for another screen, and null after a restart.
internal fun DriveFlow.follow(request: DriveRequest?, connected: Boolean): DriveFlow {
    val mine = request?.takeIf { it.asker == id }
    val allowed = mine?.answer == DriveConnection.CONNECTED || (connected && intent != DriveIntent.RECONNECT)
    return when {
        step == DriveStep.CONNECTED || allowed -> copy(step = DriveStep.CONNECTED)
        mine != null -> copy(step = if (mine.answer == null) DriveStep.WAITING_GOOGLE else DriveStep.EXPLAINING)
        step == DriveStep.WAITING_GOOGLE -> copy(step = DriveStep.INTERRUPTED)
        else -> this
    }
}

internal val DriveFlowSaver: Saver<DriveFlow?, Any> =
    listSaver(save = { it.toSaved() }, restore = { driveFlowFrom(it) })

internal fun DriveFlow?.toSaved(): List<String> = if (this == null) emptyList() else listOf(id, intent.name, step.name)

internal fun driveFlowFrom(saved: List<String>): DriveFlow? {
    if (saved.size != 3) return null
    val intent = DriveIntent.entries.firstOrNull { it.name == saved[1] } ?: return null
    val step = DriveStep.entries.firstOrNull { it.name == saved[2] } ?: return null
    return DriveFlow(saved[0], intent, step)
}
