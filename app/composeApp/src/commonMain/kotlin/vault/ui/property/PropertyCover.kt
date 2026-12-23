package vault.ui.property

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.THUMB_MAX_EDGE
import vault.local.db.LocalProperty
import vault.ui.brand.FacadeDrawing
import vault.ui.components.FilePhoto

// The cover chosen by the user, or the facade drawing. The path comes from
// the Property ID: iOS moves the app folder on updates, so a stored
// absolute path would stop working.
@Composable
internal fun PropertyCover(
    session: LocalSession,
    property: LocalProperty,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    maxEdge: Int = THUMB_MAX_EDGE,
) {
    val revision by CoverRevision.value.collectAsState()
    if (property.photoPath == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
            FacadeDrawing(Modifier.fillMaxSize().padding(8.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        FilePhoto(
            session.propertyCovers.coverPath(property.id), contentDescription, modifier,
            version = revision, maxEdge = maxEdge,
        )
    }
}
