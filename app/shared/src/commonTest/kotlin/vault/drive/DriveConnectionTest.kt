package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DriveConnectionTest {
    @Test fun googlesScreenDecides() = driveTest { f ->
        f.drive.disconnect()
        val answers = mapOf(
            DriveGrant.Refused to DriveConnection.REFUSED,
            DriveGrant.NeedsUser to DriveConnection.REFUSED,
            DriveGrant.NotEnabled to DriveConnection.NOT_ENABLED,
            DriveGrant.Unreachable to DriveConnection.UNREACHABLE,
        )
        for ((grant, connection) in answers) {
            f.access.screen = { grant }
            assertEquals(connection, f.drive.connect())
            assertEquals(DriveSettings(), f.drive.settings.value)
        }
    }

    @Test fun theFirstRequestAlsoDecides() = driveTest { f ->
        f.drive.disconnect()
        val refusals = mapOf(
            FakeRefusal(403, "insufficientPermissions") to DriveConnection.REFUSED,
            FakeRefusal(401, "authError") to DriveConnection.REFUSED,
            // The Drive API is off in the Google Cloud project.
            FakeRefusal(403, "accessNotConfigured") to DriveConnection.NOT_ENABLED,
        )
        for ((refusal, connection) in refusals) {
            f.google.onCall = { refusal }
            assertEquals(connection, f.drive.connect())
            assertEquals(false, f.drive.settings.value.connected)
        }
    }

    @Test fun connectingRequiresAConfirmedIdentity() = driveTest { f ->
        f.drive.disconnect()
        f.google.onCall = { throw IOException("no signal") }
        assertEquals(DriveConnection.UNREACHABLE, f.drive.connect())
        assertEquals(emptyList(), f.pauses, "somebody is looking at the screen")
        f.google.onCall = { null }
        f.google.permissionId = null
        assertEquals(DriveConnection.REFUSED, f.drive.connect())
        assertEquals(DriveSettings(), f.drive.settings.value)
    }

    @Test fun theEmailMayComeLater() = driveTest { f ->
        f.drive.disconnect()
        f.google.account = null
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        assertEquals(DriveSettings(connected = true), f.drive.settings.value)
        f.google.account = "ana@example.test"
        f.save(DriveContents.PDF)
        f.drive.run()
        assertEquals("ana@example.test", f.drive.settings.value.account)
    }

    @Test fun googleMayNeverInformTheEmail() = driveTest { f ->
        f.drive.disconnect()
        f.google.account = null
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(null, f.drive.settings.value.account)
    }

    @Test fun aLateAnswerCannotRestoreTheGrantAfterDisconnect() = driveTest { f ->
        val checking = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        f.access.screen = { DriveGrant.Granted("late") { _, _ -> error("activated superseded consent") } }
        f.google.onCall = { checking.complete(Unit); resume.await(); null }
        val pending = async { f.drive.connect() }
        checking.await()
        f.drive.disconnect()
        resume.complete(Unit)
        assertEquals(DriveConnection.REFUSED, pending.await())
        f.restart()
        assertEquals(DriveSettings(), f.drive.settings.value)
    }

    @Test fun aNewAccountWithoutEmailNeedsConfirmationForEachEarlierReport() = driveTest { f ->
        f.drive.disconnect()
        f.google.account = null
        f.drive.connect()
        val next = f.newVersion()
        f.save(DriveContents.PDF)
        f.save(DriveContents.PDF, next)
        f.google.permissionId = "user-2"
        f.restart()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        f.restart()
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(emptyList(), f.google.tree())
        f.drive.retry(f.inspectionId, next.id)
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertIs<DriveCopy.Saved>(f.copy(next))
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.RECONNECT, needsConfirmation = true), f.copy())
        assertEquals(1, f.google.sent().size)
    }

    @Test fun aFailedAccountLookupCannotHandAnEarlierQueueToTheNewToken() = driveTest { f ->
        f.save()
        f.google.permissionId = "user-2"
        f.access.screen = { DriveGrant.Granted("candidate") { _, _ -> error("activated unverified account") } }
        f.google.onCall = { throw IOException("no signal") }
        assertEquals(DriveConnection.UNREACHABLE, f.drive.connect())
        f.google.onCall = { null }
        f.restart()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(emptyList(), f.google.tree())
    }

    @Test fun aVerifiedAnswerActivatesOnlyTheConfirmedOwner() = driveTest { f ->
        val owners = mutableListOf<String>()
        f.access.screen = { DriveGrant.Granted("candidate") { owner, persist -> owners += owner; persist() } }
        f.google.permissionId = "user-2"
        f.google.account = "new@example.test"
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        assertEquals(listOf("user-2"), owners)
        f.restart()
        assertEquals("new@example.test", f.drive.settings.value.account)
    }

    @Test fun whatWasAskedWithoutAConnectionWaitsForIt() = driveTest { f ->
        f.drive.disconnect()
        f.save(DriveContents.PDF)
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.RECONNECT), f.copy())
        assertEquals(null, f.schedule.wifiOnly)
        f.drive.connect()
        assertEquals(false, f.schedule.wifiOnly)
        f.drive.run()
        assertIs<DriveCopy.Saved>(f.copy())
    }

    @Test fun theSilentTokenDecidesToo() = driveTest { f ->
        val expected = mapOf(
            DriveGrant.NeedsUser to DriveProblem.RECONNECT,
            DriveGrant.NotEnabled to DriveProblem.REFUSED_BY_GOOGLE,
        )
        for ((grant, problem) in expected) {
            f.access.grant = { grant }
            f.save(DriveContents.PDF)
            assertEquals(DriveRun.STOPPED, f.drive.run())
            assertEquals(DriveCopy.Stopped(DriveContents.PDF, problem), f.copy())
        }
        f.access.grant = { DriveGrant.Unreachable }
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.RETRY, f.drive.run())
    }
}
