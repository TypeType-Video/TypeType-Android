package dev.typetype.android.feature.subscriptions

import dev.typetype.android.core.ui.components.videoGridStyle
import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.VideoCardSkeleton

@Composable
internal fun SubscriptionsLoadingGrid() {
    val grid = videoGridStyle()
    val description = stringResource(R.string.subscriptions_preparing)
    LazyVerticalGrid(
        columns = grid.cells,
        modifier = Modifier.fillMaxSize().semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xl),
        userScrollEnabled = false,
    ) {
        items((0 until 6).toList(), key = { it }) { VideoCardSkeleton(grid.format(leads = it == 0)) }
    }
}
