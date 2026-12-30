package vault.local

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import okio.FileSystem
import vault.local.db.VaultDatabase
import vault.local.db.localDatabaseBuilder
import vault.queue.QueueStatus

// SyncMode selects the production path. LOCAL_ONLY is the L1 default for
// the local journey: no network workers run, no confirmation is fabricated.
// WITH_SERVER_SYNC keeps the optional API integration (upload workers on).
enum class SyncMode {
    LOCAL_ONLY, WITH_SERVER_SYNC
}

// SyncIndicator mirrors server sync only. Local durability is reported
// separately via storedLocally ("Salvo neste dispositivo").
enum class SyncIndicator {
    LOCAL_ONLY, QUEUED, UPLOADING, CONFIRMED, FAILED
}

data class StorageStatus(
    val storedLocally: Boolean,
    val sync: SyncIndicator,
)

fun QueueStatus.toSyncIndicator(): SyncIndicator = when (this) {
    QueueStatus.QUEUED -> SyncIndicator.QUEUED
    QueueStatus.UPLOADING -> SyncIndicator.UPLOADING
    QueueStatus.CONFIRMED -> SyncIndicator.CONFIRMED
    QueueStatus.FAILED -> SyncIndicator.FAILED
}

// Single gate for every network worker (UploadPump, WorkManager, BGTask).
fun uploadsEnabled(mode: SyncMode): Boolean = mode == SyncMode.WITH_SERVER_SYNC

// LocalSession is the local application core: database, repositories,
// originals, navigation progress and the sync policy in one place.
// UI layers receive this instead of calling VaultApi directly.
class LocalSession(
    val db: VaultDatabase,
    val filesDir: String,
    val syncMode: SyncMode,
    private val fs: FileSystem = FileSystem.SYSTEM,
    private val freeSpace: FreeSpace = FreeSpace { null },
) {
    val repository = LocalVaultRepository(db)
    val overviews = LocalOverviewRepository(db)
    val coverage = VaultCoverage(db)
    val journey = JourneySnapshotRepository(db)
    val cards = InspectionCardRepository(db)
    val originals = OriginalStore(fs, filesDir)
    val derivatives = DerivativeStore(fs, filesDir, platformScaler())
    val propertyCovers = PropertyCovers(filesDir, fs)
    val navigation = NavigationStore(fs, filesDir)
    val profiles = AuthorProfileStore(fs, filesDir)
    val starter = JourneyStarter(db, profiles)
    val exitCandidates = ExitCandidates(db)
    val kindChange = InspectionKindChange(db, profiles)
    val trust = TrustStore(db)
    val findingProblems = FindingProblemRepository(db)
    val findings = FindingRowRepository(db)
    val roomPresets = RoomPresetRepository(db)
    val inspectionRemoval = InspectionRemovalRepository(db, originals, derivatives, filesDir, fs)
    val propertyRemoval = PropertyRemovalRepository(db, propertyCovers)
    val orphanSweep = OrphanSweep(db, fs, filesDir)
    val eraseEverything = EraseEverything(db, fs, filesDir)
    val theme by lazy { ThemeChoice(ThemePreference(fs, filesDir), eraseEverything.interrupted()) }
    val occurrences = LocalOccurrenceRepository(db)
    val occurrenceRows = OccurrenceRowRepository(db, originals)
    val occurrenceRemoval = OccurrenceRemovalRepository(db, originals, derivatives)
    val intake = PhotoIntake(db, repository, occurrences, originals, derivatives, PendingCaptures(fs, filesDir))
    val compare = CompareRepository(db)
    val entryReferences = EntryReferenceRepository(db)
    val inspector = AiInspectorRepository(db)
    val diff = VisualDiffRepository(db)

    // Opened on first use, away from the main thread: the platform key
    // store is slow. One signer serves the whole session.
    val signer: InstallationSigner by lazy { platformSigner(filesDir) }
    val sealer: LocalSealer by lazy { LocalSealer(db, originals, signer, fs) }
    val reports: ReportGenerator by lazy { ReportGenerator(db, filesDir, originals, derivatives, signer, fs, freeSpace) }
    val finisher = InspectionFinisher(lazy { sealer }, lazy { reports })

    val uploadsAllowed: Boolean get() = uploadsEnabled(syncMode)

    // Safe to run on every start; see StartupChecks. Queue corruption is
    // reported, never thrown and never hidden.
    suspend fun startup(): SessionStartup =
        StartupChecks(db, fs, filesDir, originals, derivatives, eraseEverything).run()
            .also { theme.afterStartup() }

    // Call once per start, after pending captures were recovered. A failed
    // queue import means some photos have no row yet: nothing is swept.
    suspend fun sweepOrphans(startup: SessionStartup): Int {
        if (startup.migrationError != null) return 0
        val pending = intake.pending
        return orphanSweep.sweep(pending.list().map { pending.photoPath(it.photoId) }.toSet())
    }

    // Delete one photo end to end: findings, row, original, then the
    // derivatives. A view still open could rebuild a thumbnail for as long
    // as the original exists, so it goes first. Sealed inspections stay
    // frozen (repository throws).
    suspend fun deleteEvidence(evidenceId: String) {
        withContext(NonCancellable) { repository.deleteEvidence(evidenceId) }
        cleanAfterCommit { originals.deleteOriginal(evidenceId) }
        cleanAfterCommit { derivatives.deleteDerivatives(evidenceId) }
    }

    // Manual display correction: DRAFT-only rotation. Original bytes stay
    // immutable; derivatives are dropped so the next display regenerates
    // from the verified original with the frozen rotation applied at seal.
    suspend fun correctEvidenceOrientation(evidenceId: String, degrees: Int) {
        repository.setDisplayRotation(evidenceId, degrees)
        derivatives.deleteDerivatives(evidenceId)
    }

    fun close() {
        db.close()
    }
}

fun openLocalSession(
    filesDir: String,
    syncMode: SyncMode = SyncMode.LOCAL_ONLY,
    fs: FileSystem = FileSystem.SYSTEM,
    freeSpace: FreeSpace = FreeSpace { null },
): LocalSession {
    val db = localDatabaseBuilder("$filesDir/vault/vault.db").build()
    return LocalSession(db, filesDir, syncMode, fs, freeSpace)
}
