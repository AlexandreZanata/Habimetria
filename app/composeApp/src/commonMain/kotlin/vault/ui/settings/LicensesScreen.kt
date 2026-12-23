package vault.ui.settings

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
import vault.composeapp.generated.resources.Res
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible

private const val LICENSES_FILE = "files/licenses.txt"

// Notices of the open source software inside the app. The file is long, so
// each paragraph is its own lazy row.
@Composable
fun LicensesScreen() {
    val data = rememberLoader { readLicenseNotices() }
    val notices = data.value
    if (notices == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            if (loading) RowsSkeleton()
        }
        return
    }
    ListScreen(state = rememberLazyListState()) {
        item(key = "heading") {
            ScreenHeading(LicenseStrings.title, if (notices.isEmpty()) LicenseStrings.missing else LicenseStrings.body)
        }
        notices.forEachIndexed { block, notice ->
            item(key = "title-$block") { SectionTitle(notice.title) }
            itemsIndexed(notice.paragraphs, key = { index, _ -> "text-$block-$index" }) { _, text -> SupportingText(text) }
        }
    }
}

// Without the file the screen says so; it is never a reason to fail.
private suspend fun readLicenseNotices(): List<LicenseNotice> = try {
    parseLicenseNotices(Res.readBytes(LICENSES_FILE).decodeToString())
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    emptyList()
}
