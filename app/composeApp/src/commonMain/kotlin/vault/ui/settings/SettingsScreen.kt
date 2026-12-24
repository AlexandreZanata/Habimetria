package vault.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.drive.DriveExport
import vault.local.ThemeMode
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.account.AccountState
import vault.ui.account.AccountStrings
import vault.ui.account.accountOffered
import vault.ui.components.ActionRow
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.PanelCard
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.drive.DriveSettingsStrings
import vault.ui.drive.DriveStrings

private class Entry(val title: String, val icon: ImageVector, val route: Route, val supporting: String? = null)

// Everything that is not about one Inspection. Groups follow
// docs/02-product/local_navigation_ux.md.
@Composable
fun SettingsScreen(container: AppContainer) {
    val open = container.navigator::navigate
    ScrollScreen {
        Entries(open, Entry(SettingsStrings.myData, Icons.Outlined.Person, Route.MyData, SettingsStrings.myDataSupporting))
        Appearance(container)
        SectionTitle(SettingsStrings.lists)
        Entries(
            open,
            Entry(SettingsStrings.rooms, Icons.Outlined.MeetingRoom, Route.RoomPresets, SettingsStrings.roomsSupporting),
            Entry(SettingsStrings.problems, Icons.Outlined.ReportProblem, Route.FindingProblems, SettingsStrings.problemsSupporting),
        )
        container.drive?.let { DriveEntry(it, open) }
        SectionTitle(SettingsStrings.received)
        Entries(open, Entry(SettingsStrings.verify, Icons.AutoMirrored.Outlined.FactCheck, Route.VerifyReport(), SettingsStrings.verifySupporting))
        if (accountOffered(container.account)) container.account?.let { AccountEntry(it.state, open) }
        SectionTitle(SettingsStrings.about)
        Entries(
            open,
            Entry(SettingsStrings.help, Icons.AutoMirrored.Outlined.HelpOutline, Route.Help),
            Entry(SettingsStrings.privacy, Icons.Outlined.PrivacyTip, Route.Privacy, SettingsStrings.privacySupporting),
            Entry(SettingsStrings.aboutApp, Icons.Outlined.Info, Route.About),
            Entry(SettingsStrings.licenses, Icons.Outlined.Description, Route.Licenses),
        )
    }
}

@Composable
private fun DriveEntry(drive: DriveExport, open: (Route) -> Unit) {
    val settings by drive.settings.collectAsState()
    val state = DriveSettingsStrings.state(settings)
    SectionTitle(SettingsStrings.yourReports)
    Entries(open, Entry(DriveStrings.name, Icons.Outlined.CloudUpload, Route.GoogleDrive, state))
}

@Composable
private fun AccountEntry(state: AccountState, open: (Route) -> Unit) {
    SectionTitle(SettingsStrings.yourAccount)
    Entries(open, Entry(AccountStrings.name, Icons.Outlined.AccountCircle, Route.Account, AccountStrings.row(state.saved, state.phase)))
}

@Composable
private fun Entries(open: (Route) -> Unit, vararg entries: Entry) = RowsCard {
    entries.forEachIndexed { index, entry ->
        if (index > 0) RowDivider()
        ActionRow(entry.title, { open(entry.route) }, icon = entry.icon, supporting = entry.supporting)
    }
}

// The choice is applied at once and written to a file off the main thread.
@Composable
private fun Appearance(container: AppContainer) {
    val chosen by container.theme.mode.collectAsState()
    val action = rememberActionRunner()
    SectionTitle(SettingsStrings.appearance)
    PanelCard {
        ChipGroup {
            ThemeMode.entries.forEach { mode ->
                ChoiceChip(
                    SettingsStrings.theme(mode), selected = chosen == mode,
                    onClick = { action.run { withContext(Dispatchers.Default) { container.theme.select(mode) } } },
                )
            }
        }
        SupportingText(SettingsStrings.appearanceSupporting)
        ErrorNotice(action.error)
    }
}
