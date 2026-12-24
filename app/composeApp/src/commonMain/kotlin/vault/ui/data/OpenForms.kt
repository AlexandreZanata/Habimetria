package vault.ui.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

internal interface SavedForm {
    val save: AutoSave<*>
}

// Forms being filled, kept by the process and not by the screen: rotating
// the phone, choosing a PDF in another app or a failed write finds the
// same text again. A form leaves this list once it is closed and stored.
internal class OpenForms<F : SavedForm> {
    private val forms = MutableStateFlow<Map<String, F>>(emptyMap())

    suspend fun open(id: String, load: suspend () -> F): F {
        forms.value[id]?.let { return it }
        val loaded = load()
        // Two callers may load at once; both must type into the same form.
        val before = forms.getAndUpdate { if (id in it) it else it + (id to loaded) }
        return before[id] ?: loaded
    }

    fun current(id: String): F? = forms.value[id]

    // False when something typed is still not on disk.
    suspend fun settle(id: String): Boolean = forms.value[id]?.save?.flush() ?: true

    fun forget(id: String) = forms.update { it - id }
}

internal val openReports = OpenForms<ReportForm>()
internal val openProfile = OpenForms<ProfileForm>()

// Meus dados is one record, so its form has one fixed name.
internal const val PROFILE_FORM = "profile"
