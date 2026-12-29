package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.feed.VideoAvailability
import dev.typetype.android.domain.feed.availabilityAt

@Composable
internal fun BoxScope.VideoThumbnailBadges(
    video: Video,
    edgePadding: Dp = 8.dp,
    compact: Boolean = false,
) {
    val availability = video.availabilityAt(System.currentTimeMillis())
    if (availability == VideoAvailability.MembersOnly) {
        VideoMembershipBadge(
            compact = compact,
            modifier = Modifier.align(Alignment.TopStart).padding(edgePadding),
        )
    }
    // One row for both: on a narrow image the status gives way to the duration instead of running under it.
    Row(
        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(edgePadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.weight(1f, fill = false)) { VideoStatusBadge(video = video, compact = compact) }
        if (!video.isLive && availability != VideoAvailability.Scheduled && video.durationSeconds > 0L) {
            VideoDurationBadge(
                durationSeconds = video.durationSeconds,
                modifier = Modifier.padding(start = Space.xs),
            )
        }
    }
}
