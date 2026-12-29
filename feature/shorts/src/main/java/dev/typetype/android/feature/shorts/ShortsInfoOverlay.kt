package dev.typetype.android.feature.shorts

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import android.content.res.Configuration
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.OnVideoTextShadow
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.feed.Video

@Composable
internal fun ShortsInfoOverlay(
    video: Video,
    title: String,
    stats: ShortsVideoStats,
    onOpenChannel: () -> Unit,
    onCopyTitle: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val serverBaseUrl = LocalServerBaseUrl.current
    val titleCopyEnabled = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val copyTitleLabel = stringResource(R.string.shorts_copy_title)
    var unfolded by remember(video.id) { mutableStateOf(false) }
    val copyTitle = {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onCopyTitle(title)
    }
    Column(
        // The only veil on the picture, under the words and nowhere else.
        modifier = modifier.fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color.Black.copy(alpha = 0.28f),
                    1f to Color.Black.copy(alpha = 0.72f),
                ),
            )
            .padding(start = Space.edge, top = 96.dp, end = 84.dp, bottom = 36.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Text(
            text = video.uploaderName,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(shadow = OnVideoTextShadow),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onOpenChannel)
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .wrapContentHeight(Alignment.Bottom),
        )
        Text(
            text = title,
            color = Color.White,
            style = LocalTextStyle.current.copy(shadow = OnVideoTextShadow),
            maxLines = if (unfolded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = if (titleCopyEnabled) {
                Modifier
                    .animateContentSize(Motion.quick())
                    .pointerInput(title, onCopyTitle) {
                        detectTapGestures(onTap = { unfolded = !unfolded }, onLongPress = { copyTitle() })
                    }
                    .semantics {
                        onLongClick(copyTitleLabel) {
                            copyTitle()
                            true
                        }
                    }
            } else {
                Modifier
            },
        )
        stats.viewCount?.let { views ->
            Text(
                text = stringResource(R.string.player_views_count, Formats.count(views)),
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelMedium.copy(shadow = OnVideoTextShadow),
            )
        }
    }
}
