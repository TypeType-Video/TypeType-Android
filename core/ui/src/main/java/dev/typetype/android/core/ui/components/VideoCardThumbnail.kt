package dev.typetype.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.player.VideoOpenOrigin
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

/** Remembers where the image sits; read only when the card is touched, never while scrolling. */
internal class ThumbnailPlace {
    var coordinates: LayoutCoordinates? = null

    fun markOn(origin: VideoOpenOrigin, imageUrl: String?, title: String?, cornerPx: Float) {
        val placed = coordinates?.takeIf { it.isAttached } ?: return
        origin.mark(placed.boundsInWindow(), imageUrl, title, cornerPx)
    }
}

internal val VideoCardFormat.imageRadius: Dp
    get() = if (this == VideoCardFormat.Large) Radius.card else Radius.image

@Composable
internal fun VideoCardThumbnail(
    imageUrl: String,
    format: VideoCardFormat,
    watched: Boolean,
    progressFraction: Float,
    place: ThumbnailPlace,
    modifier: Modifier = Modifier,
    badges: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .onPlaced { place.coordinates = it }
            .clip(RoundedCornerShape(format.imageRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        SkeletonImage(
            imageUrl = imageUrl,
            contentDescription = null,
            crossfadeMillis = 200,
            modifier = Modifier.fillMaxSize(),
        )
        if (watched) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
            if (format == VideoCardFormat.Large) {
                WatchedBadge(Modifier.align(Alignment.TopEnd).padding(Space.sm))
            }
        }
        badges()
        if (!watched) {
            WatchProgressBar(progressFraction, Modifier.align(Alignment.BottomStart))
        }
    }
}

@Composable
internal fun rememberThumbnailPlace(): ThumbnailPlace = remember { ThumbnailPlace() }

@Composable
internal fun imageCornerPx(format: VideoCardFormat): Float =
    with(LocalDensity.current) { format.imageRadius.toPx() }

@Composable
internal fun WatchedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(Color.Black.copy(alpha = 0.7f))
            .padding(horizontal = Space.sm, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(Space.xs))
        Text(
            text = stringResource(R.string.watched_indicator),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}
