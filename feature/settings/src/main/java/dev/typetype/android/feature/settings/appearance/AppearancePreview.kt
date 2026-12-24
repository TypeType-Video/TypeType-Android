package dev.typetype.android.feature.settings.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.preferences.AppPreferences
import dev.typetype.android.domain.preferences.AppearancePersonality

/**
 * A small piece of the app drawn with the choices of the moment: a thumbnail with its progress, a title in the
 * chosen letters and a button in the chosen accent. It changes as each choice is made.
 */
@Composable
fun AppearancePreview(state: AppPreferences, modifier: Modifier = Modifier) {
    val manga = state.appearancePersonality == AppearancePersonality.Manga
    Surface(
        modifier = modifier.fillMaxWidth().rotate(if (manga && state.mangaPanelTilt) -1f else 0f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (manga) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null,
    ) {
        Box(Modifier.fillMaxWidth().height(PREVIEW_HEIGHT)) {
            if (manga && state.mangaScreentone) MangaPreviewTexture()
            Row(
                modifier = Modifier.fillMaxWidth().padding(Space.md),
                horizontalArrangement = Arrangement.spacedBy(Space.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviewThumbnail()
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(
                        text = stringResource(if (manga) R.string.appearance_manga else R.string.appearance_classic),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.appearance_preview_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewThumbnail() {
    Box(
        modifier = Modifier
            .size(width = 112.dp, height = 63.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.Center).size(28.dp),
        )
        Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(0.6f).height(3.dp).background(MaterialTheme.colorScheme.primary),
        )
    }
}

private val PREVIEW_HEIGHT = 88.dp

@Composable
private fun MangaPreviewTexture() {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    Canvas(Modifier.fillMaxWidth().height(PREVIEW_HEIGHT)) {
        var x = 4.dp.toPx()
        val step = 9.dp.toPx()
        while (x < size.width) {
            var y = 4.dp.toPx()
            while (y < size.height) {
                drawCircle(color, 1.dp.toPx(), Offset(x, y))
                y += step
            }
            x += step
        }
    }
}
