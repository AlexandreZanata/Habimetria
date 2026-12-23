package vault.local

import kotlinx.coroutines.test.runTest
import vault.findings.FindingPreset
import vault.local.db.LocalFindingProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FindingRowsTest {

    @Test
    fun rowsFollowRoomThenPhotoOrder() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val sala = repo.addRoom(inspection, "Sala")
            val cozinha = repo.addRoom(inspection, "Cozinha")
            val salaFirst = photo(inspection, sala.id)
            val cozinhaPhoto = photo(inspection, cozinha.id)
            val salaSecond = photo(inspection, sala.id)
            repo.addFinding(sala.id, salaSecond.id, FindingPreset.HOLE)
            repo.addFinding(cozinha.id, cozinhaPhoto.id, FindingPreset.MOISTURE, "sob a pia")
            repo.addFinding(sala.id, salaFirst.id, FindingPreset.STAIN)
            repo.moveRoom(cozinha.id, 0)

            val rows = session.findings.findingRows(inspection)
            assertEquals(listOf("Cozinha", "Sala", "Sala"), rows.map { it.roomLabel })
            assertEquals(listOf(2, 1, 3), rows.map { it.evidenceSequence })
            // No problem list was ever opened: built-in names need no seeding.
            assertEquals(listOf("Umidade", "Mancha", "Buraco"), rows.map { it.label })
            assertEquals(listOf("sob a pia", null, null), rows.map { it.note })
            assertEquals(cozinhaPhoto.id, rows.first().evidenceId)

            assertEquals(rows.drop(1), session.findings.forRoom(sala.id))
            assertTrue(session.findings.forRoom("room_missing").isEmpty())
            assertTrue(session.findings.findingRows("ins_missing").isEmpty())
        }
    }

    @Test
    fun rowPositionIsTheObservationNumberInThePdf() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val sala = repo.addRoom(inspection, "Sala")
            val cozinha = repo.addRoom(inspection, "Cozinha")
            val photos = List(3) { photo(inspection, sala.id) } + photo(inspection, cozinha.id)
            for (photo in photos.reversed()) {
                for (preset in listOf(FindingPreset.STAIN, FindingPreset.HOLE, FindingPreset.CRACK)) {
                    repo.addFinding(photo.roomId!!, photo.id, preset)
                }
            }
            val manifest = seal(inspection)
            val printed = buildPdfModel(
                "rep", "Rua", manifestSnapshot(manifest), manifest.id, manifest.canonicalSha256, manifest.signerKeyId,
            ) { 0 }.rooms.flatMap { it.findings }

            assertEquals((1..12).toList(), printed.map { it.number })
            assertEquals(
                printed.map { it.evidenceId to it.preset },
                session.findings.findingRows(inspection).map { it.evidenceId to it.label },
            )
        }
    }

    @Test
    fun sealedRowsKeepTheNameThatWasSealed() = runTest {
        withFindings {
            val problems = session.db.findingProblemDao()
            val custom = session.findingProblems.addCustom("Cupim")
            val home = property()
            val sealed = entry(home).id
            val sealedRoom = repo.addRoom(sealed, "Sala")
            repo.addFindingWithCode(sealedRoom.id, photo(sealed, sealedRoom.id).id, custom.code)
            seal(sealed)
            val draft = entry(home).id
            val draftRoom = repo.addRoom(draft, "Sala")
            repo.addFindingWithCode(draftRoom.id, photo(draft, draftRoom.id).id, custom.code)

            problems.deleteCustom(custom.code)
            problems.insert(LocalFindingProblem(custom.code, "Inseto na madeira"))
            assertEquals("Cupim", session.findings.findingRows(sealed).single().label)
            assertEquals("Cupim", session.findings.forRoom(sealedRoom.id).single().label)
            assertEquals("Inseto na madeira", session.findings.findingRows(draft).single().label)
        }
    }

    // Data written before removal was guarded can lack the type entirely,
    // and a seal made then froze the code in place of the name.
    @Test
    fun missingTypeNeverShowsItsRawCode() = runTest {
        withFindings {
            val custom = session.findingProblems.addCustom("Cupim")
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            repo.addFindingWithCode(room.id, photo(inspection, room.id).id, custom.code)
            session.db.findingProblemDao().deleteCustom(custom.code)

            val draft = session.findings.findingRows(inspection).single()
            assertEquals("Problema", draft.label)
            assertEquals(custom.code, draft.code)
            seal(inspection)
            assertEquals("Problema", session.findings.findingRows(inspection).single().label)
        }
    }
}
