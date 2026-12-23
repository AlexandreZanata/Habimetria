package vault.ui.concluded

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal sealed interface DeclarationSave {
    data object Running : DeclarationSave
    data object Done : DeclarationSave
    data class Failed(val reason: String) : DeclarationSave
}

// A declaration cannot be deleted, so registering one twice cannot be
// undone. What happened to each form is kept for the process, by the ID in
// its saved state: rotating the phone while one is being signed must not
// offer the same text again as if nothing had been registered.
internal object DeclarationSaves {
    private val all = MutableStateFlow<Map<String, DeclarationSave>>(emptyMap())
    val states: StateFlow<Map<String, DeclarationSave>> = all.asStateFlow()

    // `scope` outlives the screens. Only a form that failed can try again.
    fun start(scope: CoroutineScope, form: String, register: suspend () -> Unit) {
        val current = all.value[form]
        if (current == DeclarationSave.Running || current == DeclarationSave.Done) return
        all.update { it + (form to DeclarationSave.Running) }
        scope.launch {
            val end = try {
                register()
                DeclarationSave.Done
            } catch (e: CancellationException) {
                all.update { it - form }
                throw e
            } catch (e: Exception) {
                DeclarationSave.Failed(declarationFailureText(e))
            }
            all.update { it + (form to end) }
        }
    }

    fun clearFailure(form: String) = all.update { if (it[form] is DeclarationSave.Failed) it - form else it }
}
