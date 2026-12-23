package vault.drive

import okio.ByteString.Companion.toByteString
import okio.Path.Companion.toPath
import vault.local.AddressParts
import vault.local.pdfTestPhoto
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val HOME = "Habimetria/Rua das Flores, 42, Apto 101 - Centro/"

class DriveTreeTest {
    @Test fun onlyThePdfMakesThreeFolders() = driveTest { f ->
        val day = f.day()
        f.save(DriveContents.PDF)
        assertEquals(DriveCopy.Waiting(DriveContents.PDF, wifiOnly = false), f.copy())
        assertEquals(false, f.schedule.wifiOnly)
        assertEquals(DriveRun.DONE, f.drive.run())

        val here = "${HOME}Vistoria de entrada - $day/"
        val pdf = "Vistoria de entrada - Rua das Flores 42 Apto 101 — Centro - $day.pdf"
        assertEquals(listOf("Habimetria/", HOME, here, here + pdf), f.google.tree())
        assertContentEquals(f.fs.read(f.session.reports.pdfPath(f.report.id).toPath()) { readByteArray() }, f.google.named(pdf).bytes)
        assertEquals("application/pdf", f.google.named(pdf).mime)
        val saved = assertIs<DriveCopy.Saved>(f.copy())
        assertEquals(DriveContents.PDF, saved.contents)
        assertEquals("https://drive.google.com/${f.google.named("Vistoria de entrada - $day").id}", saved.link)
        assertEquals("https://drive.google.com/${f.google.named("Habimetria").id}", f.drive.settings.value.folderLink)
        assertTrue(f.drive.hasCopy(f.inspectionId))
    }

    @Test fun photosAreNumberedByRoomAndKeepTheirBytes() = driveTest { f ->
        val day = f.day()
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())

        val here = "${HOME}Vistoria de entrada - $day/"
        assertEquals(
            listOf(
                "Habimetria/", HOME, here,
                "${here}Fotos/",
                "${here}Fotos/01 Sala/",
                "${here}Fotos/01 Sala/01 Visão geral.jpg",
                "${here}Fotos/01 Sala/02 Detalhe do problema.jpg",
                "${here}Fotos/02 Sala/",
                "${here}Fotos/02 Sala/01 Paredes.jpg",
                "${here}Vistoria de entrada - Rua das Flores 42 Apto 101 — Centro - $day.pdf",
            ).sorted(),
            f.google.tree(),
        )
        assertEquals(pdfTestPhoto().toByteString(), f.google.named("01 Paredes.jpg").bytes!!.toByteString())
        assertEquals("image/jpeg", f.google.named("01 Paredes.jpg").mime)
        assertTrue(f.google.sent().first().endsWith(".pdf"), "the PDF leaves first")
        assertEquals(DriveContents.PDF_AND_PHOTOS, assertIs<DriveCopy.Saved>(f.copy()).contents)
    }

    @Test fun photosLaterAreAddedToThePdfThatIsThere() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        f.save(DriveContents.PDF_AND_PHOTOS)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(4, f.google.sent().size)
        assertEquals(4, f.google.sent().distinct().size)
        assertEquals(DriveContents.PDF_AND_PHOTOS, f.drive.settings.value.lastContents)
    }

    @Test fun anotherVersionSendsOnlyItsPdf() = driveTest { f ->
        f.save()
        f.drive.run()
        val before = f.google.sent().size
        val second = f.newVersion()
        f.save(report = second)
        assertEquals(DriveRun.DONE, f.drive.run())
        val added = f.google.sent().drop(before)
        assertEquals(1, added.size, "$added")
        assertTrue(added.single().endsWith(" - v2.pdf"))
        assertIs<DriveCopy.Saved>(f.copy(second))
        assertIs<DriveCopy.Saved>(f.copy())
    }

    @Test fun samePlaceTwiceStaysApart() = driveTest { f ->
        f.save()
        f.drive.run()
        val first = f.google.tree()
        val other = f.conclude(AddressParts("Rua das Flores", "42", "Apto 101", "Centro"))
        f.save(report = other)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals((first + first - "Habimetria/").sorted(), f.google.tree())
        assertEquals(2, f.google.items.values.count { it.name == "Rua das Flores, 42, Apto 101 - Centro" })
    }

    @Test fun aPropertyRenamedLaterChangesNothing() = driveTest { f ->
        val property = f.session.repository.propertyFor(f.inspectionId)!!
        f.session.repository.updatePropertyDetails(property.id, "", "Rua Nova", "1", null, "Outro")
        f.save()
        f.drive.run()
        assertTrue(f.google.tree().contains(HOME))
        assertTrue(f.google.tree().none { "Rua Nova" in it })
    }
}
