package vault.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.FindingProblemRepository
import vault.local.ProblemOption
import vault.local.ProblemRemoval
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.shell.LocalMessenger

// Which problem types are offered. Turning one off, or removing one that
// was already used, never changes the name in existing Inspections.
@Composable
fun FindingProblemsScreen(container: AppContainer) {
    val types = container.session.findingProblems
    val data = rememberLoader { types.listAll() }
    val options = data.value
    if (options == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            if (loading) RowsSkeleton()
        }
        return
    }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    var adding by rememberSaveable { mutableStateOf(false) }
    val lastActive = options.singleOrNull { it.active }

    ScrollScreen(footer = { PrimaryButton(SettingsStrings.addProblem, { adding = true }, icon = Icons.Filled.Add) }) {
        ErrorNotice(data.error, onRetry = data::reload)
        SupportingText(SettingsStrings.problemsBody)
        RowsCard {
            options.forEachIndexed { index, option ->
                if (index > 0) RowDivider()
                ProblemRow(
                    option, last = option == lastActive, enabled = !action.busy,
                    onActive = { active ->
                        action.run {
                            withContext(Dispatchers.Default) { types.setActive(option.code, active) }
                            data.reload()
                        }
                    },
                    onRemove = {
                        action.run {
                            val removal = withContext(Dispatchers.Default) { types.deleteCustom(option.code) }
                            data.reload()
                            when (removal) {
                                ProblemRemoval.DELETED -> messenger.showRemoved(
                                    container, SettingsStrings.problemDeleted(option.label),
                                    undo = { types.addAgain(option.label) }, onUndone = data::reload,
                                )
                                ProblemRemoval.HIDDEN -> messenger.show(SettingsStrings.problemHidden(option.label))
                            }
                        }
                    },
                )
            }
        }
        ErrorNotice(action.error)
    }
    if (adding) {
        ProblemNameSheet(
            existing = options.map { it.label },
            onConfirm = {
                withContext(Dispatchers.Default) { types.addCustom(it) }
                data.reload()
            },
            onDismiss = { adding = false },
        )
    }
}

// Undo of a removal. The type may have been typed again in the meantime.
private suspend fun FindingProblemRepository.addAgain(label: String) {
    if (problemNameError(label, listAll().map { it.label }) == null) addCustom(label)
}

@Composable
private fun ProblemRow(option: ProblemOption, last: Boolean, enabled: Boolean, onActive: (Boolean) -> Unit, onRemove: () -> Unit) {
    Row(Modifier.padding(start = 16.dp, end = if (option.builtin) 16.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
        SwitchRow(
            option.label, option.active, onActive, Modifier.weight(1f),
            supporting = if (last) SettingsStrings.lastProblem else null, enabled = enabled && !last,
        )
        if (!option.builtin) {
            IconButton(onRemove, enabled = enabled && !last) {
                Icon(Icons.Outlined.DeleteOutline, SettingsStrings.removeProblem(option.label))
            }
        }
    }
}
