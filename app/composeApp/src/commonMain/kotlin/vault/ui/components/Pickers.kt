package vault.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.formatIsoDate
import vault.local.isoDateFromUtcMillis
import vault.local.utcMillisFromIsoDate
import vault.ui.Strings

// Shows 22/12/2026 and stores 2026-12-22. The whole field opens the
// calendar. An older free-typed value that is not a date stays visible
// until the user picks one.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    clearable: Boolean = false,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val shown = formatIsoDate(value) ?: value
    Box(modifier) {
        VaultTextField(
            value = shown,
            onValueChange = {},
            label = label,
            modifier = Modifier.clearAndSetSemantics {},
            error = error,
            enabled = enabled,
            readOnly = true,
            trailing = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
        )
        Box(
            Modifier.matchParentSize().clip(MaterialTheme.shapes.medium)
                .clickable(enabled, onClickLabel = Strings.chooseDate(label), role = Role.Button) { open = true }
                .semantics {
                    contentDescription = if (shown.isBlank()) label else "$label: $shown"
                    if (error != null) error(error)
                },
        )
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMillisFromIsoDate(value))
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                ButtonPair(
                    secondary = {
                        if (clearable && value.isNotBlank()) {
                            SecondaryButton(Strings.notInformed, { onValueChange(""); open = false })
                        } else {
                            SecondaryButton(Strings.cancel, { open = false })
                        }
                    },
                    primary = {
                        PrimaryButton(Strings.confirm, enabled = state.selectedDateMillis != null, onClick = {
                            state.selectedDateMillis?.let { onValueChange(isoDateFromUtcMillis(it)) }
                            open = false
                        })
                    },
                    // The dialog already leaves 6 dp on the right and 8 dp below.
                    modifier = Modifier.padding(start = 20.dp, end = 14.dp, bottom = 12.dp),
                )
            },
        ) { DatePicker(state) }
    }
}

// Pick one of a short closed list, with a way back to nothing chosen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceField(
    value: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onValueChange: (T?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    helper: String? = null,
    enabled: Boolean = true,
    clearLabel: String? = Strings.notInformed,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { if (enabled) open = it }, modifier = modifier) {
        VaultTextField(
            value = value?.let(optionLabel).orEmpty(),
            onValueChange = {},
            label = label,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
            helper = helper,
            error = error,
            enabled = enabled,
            readOnly = true,
            trailing = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (clearLabel != null && value != null) {
                DropdownMenuItem(text = { Text(clearLabel) }, onClick = { onValueChange(null); open = false })
            }
            options.forEach { option ->
                DropdownMenuItem(text = { Text(optionLabel(option)) }, onClick = { onValueChange(option); open = false })
            }
        }
    }
}
