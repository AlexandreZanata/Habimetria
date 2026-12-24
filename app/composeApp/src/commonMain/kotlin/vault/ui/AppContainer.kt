package vault.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import okio.FileSystem
import vault.documents.PlatformDocuments
import vault.drive.DriveExport
import vault.local.FinishJobs
import vault.local.LocalSession
import vault.local.PlanRenderer
import vault.local.ThemeMode
import vault.local.ThemePreference
import vault.local.platformLocationTracker
import vault.nav.VaultNavigator
import vault.ui.account.AccountTraces
import vault.ui.account.OptionalAccount
import vault.ui.capture.CaptureController
import vault.ui.capture.LocationAccess
import vault.ui.capture.LocationPrompt
import vault.ui.capture.PhotoCapture
import vault.ui.files.LocalFilePicker

// Everything that must outlive a screen: the database session, where the
// user is, the photo being taken and the PDF being written. One instance
// per process; `scope` lives as long as the process and runs on the main
// thread, where navigation state belongs.
class AppContainer(
    val session: LocalSession,
    val scope: CoroutineScope,
    val camera: PhotoCapture,
    val location: LocationAccess,
    val files: LocalFilePicker,
    val documents: PlatformDocuments,
    renderer: PlanRenderer,
    val versionName: String,
    // Null until the page is published; the entry in Privacidade is hidden.
    val privacyPolicyUrl: String? = null,
    // Null on iOS and in builds without the account.
    val account: OptionalAccount? = null,
    // Null only on iOS, which never had an account to leave.
    val accountTraces: AccountTraces? = null,
    // Null where it is not offered: iOS, phones without Google services and
    // builds with the feature off.
    val drive: DriveExport? = null,
) {
    val navigator = VaultNavigator()
    private val tracker by lazy { platformLocationTracker() }
    val capture = CaptureController(scope, camera, session.intake.pending, location) { record, bytes ->
        session.intake.store(record, bytes, tracker.lastClaim())
    }
    val finishing = FinishJobs(CoroutineScope(scope.coroutineContext + Dispatchers.Default), session.finisher, renderer)
    val locationPrompt = LocationPrompt(session.filesDir)
    val startup = AppStartup(session, navigator, scope)
    val theme = ThemeChoice(ThemePreference(FileSystem.SYSTEM, session.filesDir))
}

// The saved appearance, readable before the database is open.
class ThemeChoice(private val store: ThemePreference) {
    val mode = MutableStateFlow(store.load())

    fun select(mode: ThemeMode) {
        store.save(mode)
        this.mode.value = mode
    }
}
