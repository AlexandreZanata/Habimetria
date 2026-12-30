package vault.drive

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DriveFolderChangesTest {
    @Test fun aFolderInTheTrashOrGoneIsMadeAgainWithItsFiles() = driveTest { f ->
        f.save()
        f.drive.run()
        val complete = f.google.tree()
        for (name in listOf("Habimetria", "Vistoria de entrada - ${f.day()}", "Fotos", "01 Sala")) for (forever in listOf(false, true)) {
            val lost = f.google.items.values.last { it.name == name && !it.trashed }
            if (forever) f.google.deleteForever(lost) else lost.trashed = true
            f.save()
            assertEquals(DriveRun.DONE, f.drive.run(), name)
            assertEquals(complete, f.google.tree(), name)
        }
    }

    @Test fun aFileDeletedInTheDriveLeavesAgainWithTheNextTap() = driveTest { f ->
        f.save()
        f.drive.run()
        val complete = f.google.tree()
        for (name in listOf(f.google.sent().first(), "01 Paredes.jpg")) for (forever in listOf(false, true)) {
            val lost = f.google.items.values.last { it.name == name && !it.trashed }
            if (forever) f.google.deleteForever(lost) else lost.trashed = true
            val sent = f.google.sent().size
            f.save()
            assertEquals(DriveRun.DONE, f.drive.run(), name)
            assertEquals(complete, f.google.tree(), name)
            assertEquals(listOf(name), f.google.sent().drop(sent), "only what is missing")
        }
    }

    @Test fun aFileThatIsGoneNoLongerCountsAsSaved() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        f.google.deleteForever(f.google.items.values.single { it.bytes != null })
        f.google.onCall = { if (it.kind == CallKind.START) FakeRefusal(403, "storageQuotaExceeded") else null }
        f.save()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        f.drive.cancel(f.inspectionId, f.report.id)
        assertEquals(DriveCopy.None, f.copy())
        assertFalse(f.drive.hasCopy(f.inspectionId))
    }

    @Test fun aFileReplacedInTheDriveIsNotTheSame() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        val pdf = f.google.items.values.single { it.bytes != null }
        f.google.items[pdf.id] = FakeItem(pdf.id, pdf.name, pdf.mime, pdf.parent, "other".encodeToByteArray())
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(2, f.google.items.values.count { it.name == pdf.name }, "the user's own stays")
    }

    @Test fun aPreviousPdfWithOnlyAMismatchingMd5IsSentAgainBeforeThePhotos() = driveTest { f ->
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run())
        val pdf = f.google.items.values.single { it.bytes != null }
        f.google.describe = { item ->
            if (item["id"]?.jsonPrimitive?.content != pdf.id) item
            else JsonObject(item - "sha256Checksum" + ("md5Checksum" to JsonPrimitive("0".repeat(32))))
        }
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(listOf(pdf.name, pdf.name), f.google.sent().take(2))
        assertEquals(2, f.google.items.values.count { it.name == pdf.name })
    }

    @Test fun aFolderRenamedOrMovedGoesOnReceiving() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        val inspection = f.google.named("Vistoria de entrada - ${f.day()}")
        inspection.name = "Entrega das chaves"
        inspection.parent = null
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertTrue("Entrega das chaves/Fotos/02 Sala/01 Paredes.jpg" in f.google.tree())
        assertEquals(1, f.google.sent().count { it.endsWith(".pdf") })
    }

    @Test fun aFolderThatDisappearsHalfwayIsMadeAgain() = driveTest { f ->
        var pending = true
        f.google.onCall = { call ->
            if (pending && call.kind == CallKind.START && call.name.endsWith(".jpg")) {
                pending = false
                f.google.deleteForever(f.google.named("Fotos"))
            }
            null
        }
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(10, f.google.tree().size)
        assertEquals(1, f.google.sent().count { it.endsWith(".pdf") })
    }

    @Test fun aReportWhoseFolderIsGoneNoLongerSaysSaved() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        f.google.named("Habimetria").trashed = true
        val second = f.newVersion()
        f.save(DriveContents.PDF, second)
        f.drive.run()
        assertIs<DriveCopy.Saved>(f.copy(second))
        assertEquals(DriveCopy.None, f.copy())
    }

    @Test fun aRefusingFolderEndsInsteadOfGoingRound() = driveTest { f ->
        f.google.onCall = { if (it.kind == CallKind.START) FakeRefusal(404, "notFound") else null }
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(3, f.google.calls.count { it.kind == CallKind.START })
    }
}
