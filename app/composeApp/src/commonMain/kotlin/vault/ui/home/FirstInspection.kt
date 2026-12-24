package vault.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.ui.brand.brand
import vault.ui.components.FeaturedPanel
import vault.ui.components.PanelCard
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// Shown until the first Inspection exists: what the app does, in three
// steps, and what it does not ask for.
@Composable
internal fun FirstInspection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FeaturedPanel(HomeStrings.firstTitle, HomeStrings.firstBody)
        SectionTitle(HomeStrings.howTitle)
        PanelCard {
            listOf(HomeStrings.howProperty, HomeStrings.howPhotos, HomeStrings.howReport).forEachIndexed { index, text ->
                Step(index + 1, text)
            }
        }
        SupportingText(HomeStrings.noAccount)
    }
}

@Composable
private fun Step(number: Int, text: String) {
    Row(
        Modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).background(MaterialTheme.brand.mark, CircleShape), contentAlignment = Alignment.Center) {
            Text("$number", color = MaterialTheme.brand.onMark, style = MaterialTheme.typography.titleSmall)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
