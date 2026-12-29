package dev.typetype.android.feature.player.components

import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.usersettings.CaptionStyles

/**
 * A sample line drawn by the subtitle view of the player itself, so that a style setting shows what it does the
 * moment it changes. The picture behind is neither dark nor light: a text of any colour stays readable on it.
 */
@OptIn(UnstableApi::class)
@Composable
fun CaptionStylePreview(styles: CaptionStyles, modifier: Modifier = Modifier) {
    val sample = stringResource(R.string.settings_player_caption_sample)
    val description = stringResource(R.string.settings_player_caption_preview)
    val cues = remember(sample) { listOf(Cue.Builder().setText(sample).build()) }
    val grey = MaterialTheme.colorScheme.outline
    val picture = Brush.linearGradient(listOf(grey, grey.copy(alpha = 0.55f)))
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xs, vertical = Space.sm)
            .height(PREVIEW_HEIGHT)
            .clip(MaterialTheme.shapes.small)
            .background(picture)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        AndroidView(
            factory = { context -> SubtitleView(context).apply { setBottomPaddingFraction(BOTTOM_FRACTION) } },
            update = { view ->
                view.applyCaptionStyle(styles)
                // The player sizes its text from the height of the video; this small box needs a size of its own.
                view.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, PREVIEW_TEXT_SP * styles.toCaptionStyleSpec().textScale)
                view.setCues(cues)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private val PREVIEW_HEIGHT = 112.dp
private const val PREVIEW_TEXT_SP = 15f
private const val BOTTOM_FRACTION = 0.16f
