package dev.typetype.android.domain.publicplaylist

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.playback.PlaybackQueuePage
import dev.typetype.android.domain.playback.PlaybackQueuePageSource
import dev.typetype.android.domain.playback.toPlaybackQueueEntry

fun PublicPlaylistRepository.queuePages(url: String, cursor: String?): PlaybackQueuePageSource? =
    cursor?.let { page ->
        PlaybackQueuePageSource {
            load(url, page).map { loaded ->
                PlaybackQueuePage(loaded.videos.map(Video::toPlaybackQueueEntry), queuePages(url, loaded.nextPage))
            }
        }
    }
