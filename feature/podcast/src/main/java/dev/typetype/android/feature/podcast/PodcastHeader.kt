package dev.typetype.android.feature.podcast

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AlbumHeader
import dev.typetype.android.core.ui.components.albumFacts
import dev.typetype.android.domain.podcast.Podcast
import java.text.NumberFormat

@Composable
fun PodcastHeader(
    podcast: Podcast,
    loadedCount: Int,
    loadedSeconds: Long,
    hasMore: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    AlbumHeader(
        title = podcast.title,
        byline = podcast.uploaderName,
        // The total length is only true once every episode is here.
        facts = if (hasMore) {
            stringResource(R.string.podcast_loaded_count, NumberFormat.getIntegerInstance().format(loadedCount))
        } else {
            albumFacts(loadedCount, loadedSeconds, R.plurals.podcast_episode_count)
        },
        coverUrl = podcast.thumbnailUrl,
        coverRatio = 1f,
        onPlay = onPlay,
        onShuffle = onShuffle,
        playEnabled = loadedCount > 0,
        actions = if (loadedCount == 0 && !hasMore) ({}) else null,
    )
}
