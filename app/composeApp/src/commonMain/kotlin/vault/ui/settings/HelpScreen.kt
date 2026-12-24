package vault.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.ui.AppContainer
import vault.ui.account.accountOffered
import vault.ui.components.BodyText
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.verify.DisclosureRow

// Questions first; tapping one shows its answer in place.
@Composable
fun HelpScreen(container: AppContainer) = ScrollScreen {
    HelpStrings.sections(withDrive = container.drive != null, withAccount = accountOffered(container.account)).forEach { section ->
        SectionTitle(section.title)
        RowsCard {
            section.topics.forEachIndexed { index, topic ->
                if (index > 0) RowDivider()
                TopicRow(topic)
            }
        }
    }
}

@Composable
private fun TopicRow(topic: HelpTopic) {
    var open by rememberSaveable(topic.question) { mutableStateOf(false) }
    DisclosureRow(topic.question, open, { open = !open })
    if (open) BodyText(topic.answer, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
}
