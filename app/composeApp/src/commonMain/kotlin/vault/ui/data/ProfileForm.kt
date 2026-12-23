package vault.ui.data

import androidx.compose.runtime.Stable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.AuthorProfile
import vault.ui.AppContainer

// The open form of `Meus dados`. A CPF typed and then switched off stays
// here until the screen closes; the store never writes it.
@Stable
internal class ProfileForm(container: AppContainer, stored: AuthorProfile) : SavedForm {
    private val profiles = container.session.profiles
    override val save = AutoSave<AuthorProfile>(container.scope) { profile ->
        withContext(Dispatchers.Default) { profiles.save(profile) }
    }
    val draft = FormDraft(stored, ProfileInput.entries, ::profileAccepts, save::changed)

    fun rememberCpf(on: Boolean) {
        if (!on) draft.discardPending(listOf(ProfileInput.CPF))
        draft.change { it.copy(rememberCpf = on) }
    }

    // Nothing typed before this may be written after it. The text leaves
    // the screen only once it has left the disk.
    suspend fun erase() = save.exclusive {
        withContext(Dispatchers.Default) { profiles.clear() }
        draft.discardPending()
        draft.change { AuthorProfile() }
        save.discard()
    }

    fun problem(input: ProfileInput): FieldProblem? = draft.pending[input]?.let { personalProblem(input.style, it) }
}

internal suspend fun openProfileForm(container: AppContainer): ProfileForm =
    openProfile.open(PROFILE_FORM) { ProfileForm(container, container.session.profiles.load()) }
