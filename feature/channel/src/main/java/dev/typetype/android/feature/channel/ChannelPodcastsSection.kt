package dev.typetype.android.feature.channel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.podcast.Podcast

@Composable
internal fun ChannelPodcastsSection(podcasts: List<Podcast>, onOpenPodcast: (String) -> Unit) {
    val serverBaseUrl = LocalServerBaseUrl.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        Text(
            text = stringResource(R.string.channel_podcasts_section),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = Space.edge).semantics { heading() },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.edge),
            horizontalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            items(podcasts, key = { it.url }) { podcast ->
                PodcastCard(podcast = podcast, serverBaseUrl = serverBaseUrl, onClick = { onOpenPodcast(podcast.url) })
            }
        }
    }
}

@Composable
private fun PodcastCard(
    podcast: Podcast,
    serverBaseUrl: String?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(168.dp).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        AsyncImage(
            model = buildImageUrl(serverBaseUrl, podcast.thumbnailUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small),
        )
        Text(
            text = podcast.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = pluralStringResource(
                R.plurals.podcast_episode_count,
                podcast.episodeCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                podcast.episodeCount,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
