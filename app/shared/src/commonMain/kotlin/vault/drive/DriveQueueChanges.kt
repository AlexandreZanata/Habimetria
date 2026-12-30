package vault.drive

// What a tap or the end of a sending does to the queue. Pure changes: the
// store applies each one whole.

internal fun DriveState.asked(inspectionId: String, reportId: String, pending: DrivePending): DriveState {
    val before = report(inspectionId, reportId)
    val asked = (before ?: DriveReport(inspectionId, reportId)).copy(pending = pending)
    // Goes to the end of the queue.
    return copy(lastContents = pending.contents, reports = reports.filterNot { it == before } + asked)
}

internal fun DriveState.triedAgain(ticket: () -> String, which: (DriveReport) -> Boolean): DriveState =
    copy(reports = reports.map { report ->
        val pending = report.pending
        if (pending?.problem == null || !which(report)) report
        else report.copy(pending = DrivePending(ticket(), pending.contents))
    })

// Only what was not sent goes away.
internal fun DriveState.withdrawn(inspectionId: String, reportId: String): DriveState =
    copy(reports = reports.mapNotNull {
        if (it.inspectionId == inspectionId && it.reportId == reportId) it.withoutPending() else it
    })

internal fun DriveState.forgotten(inspectionId: String): DriveState = copy(
    folders = folders.filterKeys { !belongsTo(inspectionId, it) },
    reports = reports.filterNot { it.inspectionId == inspectionId },
)

internal fun DriveState.stopped(ticket: String, problem: DriveProblem): DriveState =
    change(ticket) { it.copy(pending = it.pending?.copy(problem = problem)) }
        .copy(lostPermission = lostPermission || (problem == DriveProblem.RECONNECT && isWaiting(ticket)))

// Photos that were already there stay part of what is saved.
internal fun DriveState.finished(ticket: String, at: String): DriveState = change(ticket) { report ->
    val contents = listOfNotNull(report.saved?.contents, report.pending?.contents).max()
    report.copy(saved = DriveSaved(contents, at), pending = null)
}.copy(lostPermission = false)

internal fun DriveState.dropped(ticket: String): DriveState = copy(reports = reports.filterNot { it.pending?.ticket == ticket })

// Another Google account: nothing of the old one is valid there. What was
// asked for stays visible, and leaves only when the user asks again.
internal fun DriveState.movedTo(user: DriveUser): DriveState = copy(
    connected = true,
    account = user.email,
    permissionId = user.permissionId,
    lostPermission = false,
    folders = emptyMap(),
    reports = reports.filter { it.pending != null }
        .map { it.copy(saved = null, pending = it.pending?.copy(problem = DriveProblem.RECONNECT, needsConfirmation = true)) },
)

private fun DriveState.change(ticket: String, change: (DriveReport) -> DriveReport): DriveState =
    copy(reports = reports.map { if (it.pending?.ticket == ticket) change(it) else it })

private fun DriveReport.withoutPending(): DriveReport? = if (saved == null) null else copy(pending = null)
