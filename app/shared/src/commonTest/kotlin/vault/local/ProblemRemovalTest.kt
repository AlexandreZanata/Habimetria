package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ProblemRemovalTest {

    @Test
    fun unusedTypeIsDeletedForGood() = runTest {
        withFindings {
            val custom = session.findingProblems.addCustom("Cupim")
            assertEquals(ProblemRemoval.DELETED, session.findingProblems.deleteCustom(custom.code))
            assertNull(session.findingProblems.resolveCode(custom.code))
        }
    }

    @Test
    fun typeUsedInADraftIsHiddenAndKeepsItsName() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val custom = session.findingProblems.addCustom("Cupim")
            val finding = repo.addFindingWithCode(room.id, photo(inspection, room.id).id, custom.code)

            assertEquals(ProblemRemoval.HIDDEN, session.findingProblems.deleteCustom(custom.code))
            assertEquals(ProblemRemoval.HIDDEN, session.findingProblems.deleteCustom(custom.code))
            assertFalse(session.findingProblems.listActive().any { it.code == custom.code })
            assertEquals("Cupim", session.findings.findingRows(inspection).single().label)

            // Once nothing uses it, the same action really deletes.
            repo.deleteFinding(finding.id)
            assertEquals(ProblemRemoval.DELETED, session.findingProblems.deleteCustom(custom.code))
        }
    }

    @Test
    fun typeUsedOnlyInASealedInspectionIsHiddenToo() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val custom = session.findingProblems.addCustom("Cupim")
            repo.addFindingWithCode(room.id, photo(inspection, room.id).id, custom.code)
            seal(inspection)

            assertEquals(ProblemRemoval.HIDDEN, session.findingProblems.deleteCustom(custom.code))
            assertEquals("Cupim", assertNotNull(session.findingProblems.resolveCode(custom.code)).label)
        }
    }

    @Test
    fun lastActiveTypeCannotBeRemoved() = runTest {
        withFindings {
            val problems = session.findingProblems
            val custom = problems.addCustom("Cupim")
            problems.listActive().filter { it.code != custom.code }.forEach { problems.setActive(it.code, false) }

            assertFailsWith<LocalValidationException> { problems.deleteCustom(custom.code) }
            assertEquals(listOf(custom), problems.listActive())
        }
    }

    // Recording and deleting at the same moment must never leave a
    // Finding whose type has no name: that name is frozen by the seal.
    @Test
    fun concurrentUseAndRemovalNeverOrphansAFinding() = runTest {
        withFindings {
            val inspection = entry(property()).id
            val room = repo.addRoom(inspection, "Sala")
            val photo = photo(inspection, room.id)
            repeat(30) { round ->
                val custom = session.findingProblems.addCustom("Tipo $round")
                val removal = withContext(Dispatchers.Default) {
                    coroutineScope {
                        val add = async { runCatching { repo.addFindingWithCode(room.id, photo.id, custom.code) } }
                        val remove = async { session.findingProblems.deleteCustom(custom.code) }
                        add.await()
                        remove.await()
                    }
                }
                val used = repo.findingsForRoom(room.id).any { it.preset == custom.code }
                assertEquals(if (used) ProblemRemoval.HIDDEN else ProblemRemoval.DELETED, removal)
                assertEquals(used, session.findingProblems.resolveCode(custom.code) != null)
            }
        }
    }

    // Two switches turned off at once must not leave nothing to choose.
    @Test
    fun hidingTheLastTwoTypesAtOnceKeepsOne() = runTest {
        withFindings {
            val problems = session.findingProblems
            val codes = problems.listActive().map { it.code }
            codes.drop(2).forEach { problems.setActive(it, false) }
            repeat(30) {
                withContext(Dispatchers.Default) {
                    codes.take(2).map { async { runCatching { problems.setActive(it, false) } } }.awaitAll()
                }
                assertEquals(1, problems.listActive().size)
                codes.take(2).forEach { problems.setActive(it, true) }
            }
        }
    }
}
