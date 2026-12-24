package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

@Composable
fun VideoCardSkeleton(format: VideoCardFormat = VideoCardFormat.Large) {
    val alpha = skeletonPulseAlpha()
    val image: @Composable (Modifier) -> Unit = { modifier ->
        TypeTypeSkeleton(
            modifier = modifier.aspectRatio(16f / 9f),
            shape = RoundedCornerShape(format.imageRadius),
            alpha = alpha,
        )
    }
    val lines: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            TypeTypeSkeletonLine(widthFraction = 1f, height = 12.dp, alpha = alpha)
            TypeTypeSkeletonLine(widthFraction = 0.72f, height = 12.dp, alpha = alpha)
            TypeTypeSkeletonLine(widthFraction = 0.45f, alpha = alpha)
        }
    }
    when (format) {
        VideoCardFormat.Large -> Column(Modifier.fillMaxWidth()) {
            image(Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                TypeTypeSkeletonCircle(size = 36.dp, alpha = alpha)
                lines(Modifier.weight(1f))
            }
        }
        VideoCardFormat.Row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            image(Modifier.width(ROW_IMAGE_WIDTH))
            lines(Modifier.weight(1f))
        }
        VideoCardFormat.Small -> Column {
            image(Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space.sm))
            lines(Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun VideoGridSkeleton(
    modifier: Modifier = Modifier,
    count: Int = DEFAULT_SKELETON_CARDS,
    minCellWidth: Dp = 280.dp,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 16.dp,
    verticalSpacing: Dp = 24.dp,
    contentDescription: String? = null,
) {
    val description = contentDescription ?: stringResource(R.string.state_loading)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCellWidth),
        modifier = modifier
            .fillMaxSize()
            .semantics { this.contentDescription = description },
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        userScrollEnabled = false,
    ) {
        items(SKELETON_CARD_SLOTS.take(count), key = { it }) { VideoCardSkeleton() }
    }
}

private const val DEFAULT_SKELETON_CARDS = 6
private val SKELETON_CARD_SLOTS = (0 until 12).toList()
