@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.google

import kotlinx.coroutines.CoroutineScope
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime_nsec_np
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.IosGoogleConsent
import vault.account.IosSessionVault
import vault.account.iosDeviceIdentity
import vault.api.platformEngine
import vault.drive.DriveSchedule
import vault.drive.GoogleDriveExport
import vault.drive.iosDriveExport
import vault.local.LocalSession
import vault.ui.account.AccountTraces
import vault.ui.account.OptionalAccount

private val CLIENT_ID = Regex("[0-9]+-[a-z0-9]+\\.apps\\.googleusercontent\\.com")
private val HTTPS = Regex("https://[a-z0-9]([a-z0-9.-]*[a-z0-9])?(:[0-9]{1,5})?")

// Build values are public. An incomplete setup must not block the local app.
internal class IosGoogle(private val session: LocalSession, private val scope: CoroutineScope) {
    private val vault = IosSessionVault(session.filesDir)
    private val phone = iosDeviceIdentity(session.filesDir)
    private val consent = IosGoogleConsent(session.filesDir, setting("GIDClientID", CLIENT_ID), GoogleBrowser()::open)

    private val entry by lazy { setting("GIDServerClientID", CLIENT_ID)?.let(consent::entry) }
    val account: OptionalAccount? by lazy { optionalAccount() }
    val accountTraces = AccountTraces(
        vault,
        forgetPhone = { try { phone.erase() } finally { consent.eraseDriveSecret() } },
        forgetGoogle = { entry?.forget() },
    )

    fun drive(schedule: DriveSchedule): GoogleDriveExport? =
        consent.driveAccess?.let { iosDriveExport(session, it, schedule) }

    private fun optionalAccount(): OptionalAccount? {
        val origin = setting("HabimetriaAccountOrigin", HTTPS) ?: return null
        val google = entry ?: return null
        val sessions = AccountSessions(
            AccountApi(origin, platformEngine()), vault, phone::id, "ios", "Apple ${UIDevice.currentDevice.model}",
            clock = { (clock_gettime_nsec_np(CLOCK_MONOTONIC.toUInt()) / 1_000_000uL).toLong() },
        )
        return OptionalAccount(sessions, google, origin, hasGoogleServices = true, scope = scope)
    }

    private fun setting(name: String, format: Regex): String? =
        (NSBundle.mainBundle.objectForInfoDictionaryKey(name) as? String)?.trim()?.takeIf(format::matches)
}
