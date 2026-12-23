package vault.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.LocalSession
import vault.local.PREVIEW_MAX_EDGE
import vault.local.THUMB_MAX_EDGE
import vault.ui.Strings
import vault.ui.brand.brand
import vault.ui.decodeImage

private sealed interface PhotoState {
    data object Loading : PhotoState
    data class Ready(val image: ImageBitmap) : PhotoState
    data object Missing : PhotoState
}

// A stored photo, by the ID of its Evidence or attachment. Files are read
// and decoded off the main thread; `rotation` is the user's correction,
// since stored originals never change. `onScrim` is for the full-screen
// viewer, where the photo sits on the dark scrim in both themes.
@Composable
fun StoredPhoto(
    session: LocalSession,
    photoId: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    rotation: Int = 0,
    large: Boolean = false,
    contentScale: ContentScale = if (large) ContentScale.Fit else ContentScale.Crop,
    onScrim: Boolean = false,
) = LoadedPhoto("$photoId/$rotation/$large", contentDescription, modifier, contentScale, onScrim) {
    val original = session.originals.originalPath(photoId)
    val small = session.derivatives.ensureForDisplay(photoId, original)
    val path = if (large && session.derivatives.hasDerivatives(photoId)) session.derivatives.previewPath(photoId) else small
    decodeImage(path, if (large) PREVIEW_MAX_EDGE else THUMB_MAX_EDGE)?.rotated(rotation)
}

// Any other image file, such as a Property cover. `version` changes when
// the file behind the same path is replaced.
@Composable
fun FilePhoto(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    version: Any? = null,
    maxEdge: Int = PREVIEW_MAX_EDGE,
    contentScale: ContentScale = ContentScale.Crop,
) = LoadedPhoto("$path/$version/$maxEdge", contentDescription, modifier, contentScale) { decodeImage(path, maxEdge) }

@Composable
private fun LoadedPhoto(
    key: String,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
    onScrim: Boolean = false,
    load: () -> ImageBitmap?,
) {
    val state by produceState<PhotoState>(PhotoState.Loading, key) {
        value = PhotoState.Loading
        val image = withContext(Dispatchers.Default) {
            try {
                load()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        value = if (image == null) PhotoState.Missing else PhotoState.Ready(image)
    }
    val colors = MaterialTheme.colorScheme
    Box(modifier.background(if (onScrim) colors.scrim else colors.surfaceVariant), contentAlignment = Alignment.Center) {
        when (val current = state) {
            PhotoState.Loading -> Unit
            is PhotoState.Ready -> Image(current.image, contentDescription, Modifier.fillMaxSize(), contentScale = contentScale)
            PhotoState.Missing -> Icon(
                Icons.Outlined.BrokenImage, contentDescription = null,
                tint = if (onScrim) MaterialTheme.brand.onChrome else colors.onSurfaceVariant,
                modifier = Modifier.semantics { this.contentDescription = Strings.photoNotFound },
            )
        }
    }
}

private fun ImageBitmap.rotated(degrees: Int): ImageBitmap {
    val turn = ((degrees % 360) + 360) % 360
    if (turn == 0) return this
    val sideways = turn == 90 || turn == 270
    val out = ImageBitmap(if (sideways) height else width, if (sideways) width else height)
    Canvas(out).apply {
        translate(out.width / 2f, out.height / 2f)
        rotate(turn.toFloat())
        drawImage(this@rotated, Offset(-width / 2f, -height / 2f), Paint())
    }
    return out
}
