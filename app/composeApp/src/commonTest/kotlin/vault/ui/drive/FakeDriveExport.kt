package vault.ui.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import vault.drive.DriveConnection
import vault.drive.DriveContents
import vault.drive.DriveCopy
import vault.drive.DriveExport
import vault.drive.DriveRun
import vault.drive.DriveSettings

// Remembers what was asked. `google` answers only when the test says so,
// and `broken` makes every call fail.
internal class FakeDriveExport(connected: Boolean = false, private val broken: Boolean = false) : DriveExport {
    override val settings = MutableStateFlow(DriveSettings(connected))
    val calls = mutableListOf<String>()
    var google = CompletableDeferred<DriveConnection>()
    var told = true

    // Set to keep Google from being told until the test says so.
    var telling: CompletableDeferred<Unit>? = null
    private val copies = MutableStateFlow<DriveCopy>(DriveCopy.None)

    override fun copy(inspectionId: String, reportId: String): Flow<DriveCopy> = copies

    override suspend fun connect(): DriveConnection {
        note("connect")
        return google.await().also { settings.value = settings.value.copy(connected = it == DriveConnection.CONNECTED) }
    }

    override suspend fun save(inspectionId: String, reportId: String, contents: DriveContents) = note("save $reportId $contents")

    override suspend fun cancel(inspectionId: String, reportId: String) = note("cancel $reportId")

    override suspend fun retry(inspectionId: String, reportId: String) = note("retry $reportId")

    override suspend fun setWifiOnly(value: Boolean) {
        settings.value = settings.value.copy(wifiOnly = value)
    }

    override suspend fun disconnect(): Boolean {
        note("disconnect")
        settings.value = DriveSettings()
        telling?.await()
        return told
    }

    override suspend fun forget(inspectionId: String) = note("forget $inspectionId")

    override suspend fun hasCopy(inspectionId: String): Boolean {
        note("hasCopy $inspectionId")
        return true
    }

    override suspend fun run() = DriveRun.DONE

    private fun note(call: String) {
        calls += call
        if (broken) error("drive failed")
    }
}
