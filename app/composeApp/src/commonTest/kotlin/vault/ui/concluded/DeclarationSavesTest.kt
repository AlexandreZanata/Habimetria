package vault.ui.concluded

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeclarationSavesTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private fun stateOf(form: String) = DeclarationSaves.states.value[form]

    @Test
    fun oneFormIsNeverRegisteredTwice() {
        val signed = CompletableDeferred<Unit>()
        var times = 0
        val register: suspend () -> Unit = { times++; signed.await() }
        DeclarationSaves.start(scope, "twice", register)
        assertEquals(DeclarationSave.Running, stateOf("twice"))
        // The screen came back after a rotation and the button was tapped.
        DeclarationSaves.start(scope, "twice", register)
        signed.complete(Unit)
        assertEquals(DeclarationSave.Done, stateOf("twice"))
        DeclarationSaves.start(scope, "twice", register)
        assertEquals(1, times)
    }

    @Test
    fun aRefusedFormSaysWhyAndCanTryAgain() {
        DeclarationSaves.start(scope, "refused") { throw IllegalArgumentException("declaration limit reached") }
        assertTrue("32" in (stateOf("refused") as DeclarationSave.Failed).reason)
        DeclarationSaves.start(scope, "refused") {}
        assertEquals(DeclarationSave.Done, stateOf("refused"))
    }

    @Test
    fun onlyAFailureIsCleared() {
        DeclarationSaves.start(scope, "failed") { error("anything") }
        DeclarationSaves.clearFailure("failed")
        assertNull(stateOf("failed"))
        DeclarationSaves.start(scope, "done") {}
        DeclarationSaves.clearFailure("done")
        assertEquals(DeclarationSave.Done, stateOf("done"))
    }
}
