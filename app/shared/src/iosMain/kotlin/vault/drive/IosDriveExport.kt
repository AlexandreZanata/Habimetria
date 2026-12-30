@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.drive

import io.ktor.client.engine.config
import io.ktor.client.engine.darwin.Darwin
import vault.local.LocalSession

// NWPathMonitor decides when a run starts. Enforce the choice again on
// URLSession requests in case the path switches in the middle of an upload.
fun iosDriveExport(session: LocalSession, access: DriveAccess, schedule: DriveSchedule): GoogleDriveExport {
    lateinit var export: GoogleDriveExport
    val engine = Darwin.config {
        configureRequest {
            if (export.settings.value.wifiOnly) {
                setAllowsCellularAccess(false)
                setAllowsExpensiveNetworkAccess(false)
            }
        }
    }
    // The HTTP client is lazy. Only this instance owns the saved queue.
    export = GoogleDriveExport(session, access, schedule, engine)
    return export
}
