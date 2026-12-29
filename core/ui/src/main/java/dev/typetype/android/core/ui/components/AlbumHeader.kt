package dev.typetype.android.core.ui.components

import android.os.Build
import androidx.annotation.PluralsRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.url.buildImageUrl

/**
 * The head of a playlist, drawn like an album: its cover, whose colours light the top of the page, its name, what it
 * holds, and one filled button to play it. [actions] replaces the play row, for a page that is being edited. The way
 * back is not here: [AlbumPinnedBar] is laid over the page and stays when this head scrolls away.
 */
@Composable
fun AlbumHeader(
    title: String,
    facts: String,
    coverUrl: String?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    byline: String? = null,
    coverRatio: Float = 16f / 9f,
    playEnabled: Boolean = true,
    extra: @Composable () -> Unit = {},
    actions: (@Composable () -> Unit)? = null,
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val image = coverUrl?.takeIf(String::isNotBlank)?.let { buildImageUrl(LocalServerBaseUrl.current, it) }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxWidth()) {
        // Blurring needs Android 12; an older phone keeps a plain top rather than a sharp, busy picture behind the text.
        if (image != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AlbumLight(image, Modifier.matchParentSize())
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = statusBar, bottom = Space.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(ALBUM_BAR_HEIGHT))
            if (image != null) AlbumCover(image, coverRatio)
            Column(
                modifier = Modifier.padding(horizontal = Space.xl).padding(top = Space.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.contentTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (!byline.isNullOrBlank()) {
                    Text(
                        text = byline,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(text = facts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.padding(top = Space.lg).height(ACTION_HEIGHT),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                if (actions != null) {
                    actions()
                } else {
                    FilledTonalIconButton(onClick = onShuffle, enabled = playEnabled) {
                        Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.playlist_shuffle))
                    }
                    Button(
                        onClick = onPlay,
                        enabled = playEnabled,
                        contentPadding = PaddingValues(start = Space.xl, end = Space.xxl),
                        modifier = Modifier.height(ACTION_HEIGHT),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text(stringResource(R.string.playlist_play), modifier = Modifier.padding(start = Space.sm))
                    }
                    extra()
                }
            }
            below()
        }
    }
}

@Composable
private fun AlbumCover(image: String, ratio: Float) {
    AsyncImage(
        model = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth(if (ratio > 1f) COVER_SHARE else SQUARE_COVER_SHARE)
            .widthIn(max = if (ratio > 1f) COVER_MAX_WIDTH else SQUARE_COVER_MAX_WIDTH)
            .aspectRatio(ratio)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun AlbumLight(image: String, modifier: Modifier) {
    val page = MaterialTheme.colorScheme.background
    Box(modifier = modifier) {
        AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().blur(LIGHT_BLUR).alpha(LIGHT_STRENGTH),
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.5f to page.copy(alpha = 0.45f), 1f to page)))
    }
}

/** What an album holds, in words: how many videos, and how long they run together when every one of them is known. */
@Composable
fun albumFacts(count: Int, totalSeconds: Long?, @PluralsRes counted: Int = R.plurals.playlist_card_video_count): String {
    val videos = pluralStringResource(counted, count, count)
    val minutes = (totalSeconds ?: 0L) / 60
    val length = when {
        minutes <= 0L -> return videos
        minutes < 60L -> stringResource(R.string.playlist_total_minutes, minutes.toInt())
        else -> stringResource(R.string.playlist_total_hours, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
    return "$videos · $length"
}

private val ACTION_HEIGHT = 48.dp
private val COVER_MAX_WIDTH = 320.dp
private val LIGHT_BLUR = 48.dp
private val SQUARE_COVER_MAX_WIDTH = 220.dp
private const val COVER_SHARE = 0.64f
private const val SQUARE_COVER_SHARE = 0.46f
private const val LIGHT_STRENGTH = 0.6f
