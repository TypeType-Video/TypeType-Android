package dev.typetype.android.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import dev.typetype.android.core.ui.components.AnimatedLoader
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.feature.player.host.LocalPlayerOpening
import dev.typetype.android.feature.player.host.POSTER_DIM
import dev.typetype.android.feature.player.components.PlayerDetailsSkeleton

@Composable
fun LoadingState() {
    val opening = LocalPlayerOpening.current
    val poster = opening?.departure
    val landed = opening?.travelling != true
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            poster?.imageUrl?.takeIf { landed }?.let { imageUrl ->
                AsyncImage(
                    model = buildImageUrl(LocalServerBaseUrl.current, imageUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = POSTER_DIM)))
            }
            if (landed) AnimatedLoader(size = 88.dp)
        }
        PlayerDetailsSkeleton(title = poster?.title)
    }
}
