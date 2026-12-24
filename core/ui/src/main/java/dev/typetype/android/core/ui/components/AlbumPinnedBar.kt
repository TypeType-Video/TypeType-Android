package dev.typetype.android.core.ui.components

import dev.typetype.android.core.ui.theme.Motion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

/**
 * The way back stays above an album at all times. As the album scrolls, the bar first turns opaque so the list never
 * runs under the clock, then takes the name once the large one has left. [scrolled] is how far the head has gone, in
 * pixels, or [Int.MAX_VALUE] when it is out of sight.
 */
@Composable
fun AlbumPinnedBar(
    title: String,
    scrolled: () -> Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val solid by remember(density) { derivedStateOf { scrolled() > with(density) { SOLID_AFTER.roundToPx() } } }
    val named by remember(density) { derivedStateOf { scrolled() > with(density) { NAMED_AFTER.roundToPx() } } }
    val backdrop by animateFloatAsState(if (solid) 1f else 0f, label = "album bar backdrop")
    val page = MaterialTheme.colorScheme.background
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(page, alpha = backdrop) }
            .statusBarsPadding()
            .padding(horizontal = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
        }
        AnimatedVisibility(visible = named, enter = fadeIn(Motion.fade()), exit = fadeOut(Motion.fade()), modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Space.xs),
            )
        }
        if (!named) Spacer(Modifier.weight(1f))
        actions()
    }
}

/** The room [AlbumPinnedBar] takes under the status bar. */
val ALBUM_BAR_HEIGHT = 48.dp
private val SOLID_AFTER = 40.dp
private val NAMED_AFTER = 200.dp
