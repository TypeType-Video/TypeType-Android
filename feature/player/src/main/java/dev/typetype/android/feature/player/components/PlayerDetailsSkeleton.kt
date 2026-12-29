package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.components.TypeTypeSkeleton
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.ui.components.TypeTypeSkeletonCircle
import dev.typetype.android.core.ui.components.TypeTypeSkeletonLine
import dev.typetype.android.core.ui.components.skeletonPulseAlpha

@Composable
internal fun PlayerDetailsSkeleton(modifier: Modifier = Modifier, title: String? = null) {
    val alpha = skeletonPulseAlpha()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.edge, end = Space.edge, top = Space.lg, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        if (title == null) {
            TitleSkeleton(alpha)
        } else {
            Text(
                text = title,
                style = MaterialTheme.typography.contentTitle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        UploaderSkeleton(alpha)
        ActionRowSkeleton(alpha)
        DescriptionSkeleton(alpha)
    }
}

@Composable
private fun TitleSkeleton(alpha: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        TypeTypeSkeletonLine(widthFraction = 1f, height = 18.dp, alpha = alpha)
        TypeTypeSkeletonLine(widthFraction = 0.72f, height = 18.dp, alpha = alpha)
    }
}

@Composable
private fun UploaderSkeleton(alpha: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        TypeTypeSkeletonCircle(size = 40.dp, alpha = alpha)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            TypeTypeSkeletonLine(widthFraction = 0.42f, height = 12.dp, alpha = alpha)
            TypeTypeSkeletonLine(widthFraction = 0.28f, alpha = alpha)
        }
        TypeTypeSkeleton(
            modifier = Modifier.width(104.dp).height(40.dp),
            alpha = alpha,
        )
    }
}

@Composable
private fun ActionRowSkeleton(alpha: Float) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        repeat(PLAYER_ACTION_PLACEHOLDERS) {
            TypeTypeSkeleton(modifier = Modifier.weight(1f).height(48.dp), alpha = alpha)
        }
    }
}

@Composable
private fun DescriptionSkeleton(alpha: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        TypeTypeSkeletonLine(widthFraction = 1f, alpha = alpha)
        TypeTypeSkeletonLine(widthFraction = 0.86f, alpha = alpha)
        TypeTypeSkeletonLine(widthFraction = 0.52f, alpha = alpha)
    }
}

private const val PLAYER_ACTION_PLACEHOLDERS = 5
