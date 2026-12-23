package vault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import vault.ui.Strings
import vault.ui.brand.brand

private val ModalWidth = Modifier.widthIn(max = 600.dp).fillMaxWidth(0.94f)

// Every question that stops the user. The confirm label repeats the
// action, and while `busy` the dialog cannot be closed or tapped twice.
// Long content scrolls between the title and the two buttons.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = Strings.cancel,
    destructive: Boolean = false,
    busy: Boolean = false,
    confirmEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = ModalWidth,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                Text(
                    title, color = MaterialTheme.brand.title, style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Column(
                    Modifier.weight(1f, fill = false).padding(top = 16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
                ButtonPair(
                    secondary = { SecondaryButton(dismissLabel, onDismiss, enabled = !busy) },
                    primary = {
                        PrimaryButton(
                            confirmLabel, onConfirm, enabled = confirmEnabled && !busy,
                            colors = if (destructive) dangerButtonColors() else actionButtonColors(),
                        )
                    },
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
    }
}

// Short task over the current screen. Scrolls and rides above the
// keyboard, so its button is always reachable. While `busy` it cannot be
// swiped or tapped away, so a refusal is never shown on a hidden sheet.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheet(
    title: String,
    onDismiss: () -> Unit,
    busy: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val held by rememberUpdatedState(busy)
    // One instance: another one would restart the sheet.
    val mayChange = remember { { target: SheetValue -> target != SheetValue.Hidden || !held } }
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = mayChange),
        modifier = ModalWidth,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !busy),
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                title, color = MaterialTheme.brand.title, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}
