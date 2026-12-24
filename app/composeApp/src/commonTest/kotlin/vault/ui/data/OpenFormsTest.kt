package vault.ui.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class OpenFormsTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined + Job())
    private val written = mutableListOf<String>()

    private inner class Form : SavedForm {
        override val save = AutoSave<String>(scope, pauseMs = 60_000) { written += it }
    }

    @Test
    fun screenOpenedAgainFindsTheSameForm() {
        val forms = OpenForms<Form>()
        val opened = mutableListOf<Form>()
        scope.launch { repeat(2) { opened += forms.open("insp") { Form() } } }
        assertSame(opened[0], opened[1])
        forms.forget("insp")
        assertNull(forms.current("insp"))
    }

    @Test
    fun settlingStoresWhatWasStillWaiting() {
        val forms = OpenForms<Form>()
        val answers = mutableListOf<Boolean>()
        scope.launch {
            forms.open("insp") { Form() }.save.changed("Ana")
            answers += forms.settle("insp")
            // Nothing open means nothing is waiting.
            answers += forms.settle("other")
        }
        assertEquals(listOf("Ana"), written)
        assertEquals(listOf(true, true), answers)
    }
}
