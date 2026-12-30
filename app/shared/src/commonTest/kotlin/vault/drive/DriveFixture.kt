package vault.drive

import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.findings.FindingPreset
import vault.local.AddressParts
import vault.local.FinishFixture
import vault.local.FinishOutcome
import vault.local.ScriptedRenderer
import vault.local.ShotCategory
import vault.local.db.LocalReport
import vault.local.newLocalId
import vault.local.pdfTestPhoto
import vault.local.printedDate

internal class FakeAccess : DriveAccess {
    var grant: () -> DriveGrant = { DriveGrant.Granted("secret-token-${discarded.size}") }
    var screen: () -> DriveGrant = { grant() }
    var revokes = true
    val discarded = mutableListOf<String>()
    val revoked = mutableListOf<String?>()
    val asked = mutableListOf<String?>()

    override suspend fun connect(): DriveGrant = screen()
    override suspend fun token(account: String?): DriveGrant { asked += account; return grant() }
    override suspend fun discard(token: String) { discarded += token }
    override suspend fun revoke(account: String?, permissionId: String?): Boolean { revoked += account; return revokes }
}

internal class FakeSchedule : DriveSchedule {
    // Null while nothing is asked for.
    var wifiOnly: Boolean? = null
    var requests = 0
    var beforeCancel = {}

    override fun request(wifiOnly: Boolean) { this.wifiOnly = wifiOnly; requests++ }
    override fun cancel() { beforeCancel(); wifiOnly = null }
}

// A concluded Inspection with real files, database and signatures: two
// Rooms called Sala, one Room without photos and one Finding.
internal class DriveFixture(val fs: FileSystem = FileSystem.SYSTEM) {
    private val finish = FinishFixture()
    val session = finish.session
    val google = FakeDrive()
    val access = FakeAccess()
    val schedule = FakeSchedule()
    val pauses = mutableListOf<Long>()
    val stateFile = "${finish.directory}/vault/drive/state.json".toPath()
    lateinit var report: LocalReport
        private set
    val inspectionId get() = report.inspectionId
    var drive = start()
        private set

    // What a dead process leaves behind is only the file.
    fun restart() { drive = start() }

    private fun start() = GoogleDriveExport(
        session, access, schedule, DriveHttp { HttpClient(google.engine) { driveTransport() } }, fs, { pauses += it },
    )

    suspend fun conclude(address: AddressParts = AddressParts("Rua das Flores", "42", "Apto 101", "Centro")): LocalReport {
        val repository = session.repository
        val property = repository.createPropertyStructured(address.street, address.number, address.complement, address.neighborhood)
        val inspection = repository.createInspection(repository.createTenancy(property.id).id)
        val rooms = listOf("Sala", "Corredor", "Sala").map { repository.addRoom(inspection.id, it) }
        photo(inspection.id, rooms[0].id, ShotCategory.OVERVIEW)
        val closeUp = photo(inspection.id, rooms[0].id, null)
        repository.addFinding(rooms[0].id, closeUp, FindingPreset.CRACK, null)
        photo(inspection.id, rooms[2].id, ShotCategory.WALLS)
        report = (finish.finisher.finish(inspection.id, ScriptedRenderer()) as FinishOutcome.Completed).report
        return report
    }

    private suspend fun photo(inspectionId: String, roomId: String, category: ShotCategory?): String {
        val id = newLocalId("ev")
        val stored = session.originals.storeOriginal(id, pdfTestPhoto())
        session.repository.recordEvidence(inspectionId, roomId, "$id.bin", "image/jpeg", stored.size, stored.sha256,
            shotCategory = category, evidenceId = id)
        return id
    }

    suspend fun newVersion(): LocalReport =
        (finish.finisher.generate(inspectionId, ScriptedRenderer(), newVersion = true) as FinishOutcome.Completed).report

    suspend fun save(contents: DriveContents = DriveContents.PDF_AND_PHOTOS, report: LocalReport = this.report) =
        drive.save(report.inspectionId, report.id, contents)

    suspend fun copy(report: LocalReport = this.report): DriveCopy = drive.copy(report.inspectionId, report.id).first()

    suspend fun day(): String = printedDate(session.repository.getInspection(inspectionId)!!.sealedAtDevice!!)

    fun close() = finish.close()
}

internal fun driveTest(fs: FileSystem = FileSystem.SYSTEM, block: suspend TestScope.(DriveFixture) -> Unit) = runTest {
    val fixture = DriveFixture(fs)
    try {
        fixture.conclude()
        fixture.drive.connect()
        block(fixture)
    } finally {
        fixture.close()
    }
}
