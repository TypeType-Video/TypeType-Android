package dev.typetype.android.feature.shorts

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.OnVideoTextShadow
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.feed.Video

@Composable
internal fun ShortsInfoOverlay(
    video: Video,
    title: String,
    stats: ShortsVideoStats,
    isSubscribed: Boolean,
    subscriptionInFlight: Boolean,
    onOpenChannel: () -> Unit,
    onCopyTitle: (String) -> Unit,
    onToggleSubscription: () -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val serverBaseUrl = LocalServerBaseUrl.current
    val titleCopyEnabled = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val copyTitleLabel = stringResource(R.string.shorts_copy_title)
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
            .padding(start = Space.edge, top = 96.dp, end = 76.dp, bottom = 36.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onOpenChannel)
                    .padding(vertical = Space.sm),
            ) {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, video.uploaderAvatarUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(Space.md))
                Text(
                    text = video.uploaderName,
                    color = Color.White,
                    style = LocalTextStyle.current.copy(shadow = OnVideoTextShadow),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (video.uploaderUrl.isNotBlank()) {
                Spacer(Modifier.width(Space.sm))
                Button(
                    onClick = onToggleSubscription,
                    enabled = !subscriptionInFlight,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSubscribed) {
                            Color.White.copy(alpha = 0.18f)
                        } else {
                            Color.White
                        },
                        contentColor = if (isSubscribed) Color.White else Color.Black,
                        disabledContainerColor = Color.White.copy(alpha = 0.18f),
                        disabledContentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = Space.md),
                    modifier = Modifier.height(36.dp),
                ) {
                    if (subscriptionInFlight) {
                        CircularProgressIndicator(
                            color = if (isSubscribed) Color.White else Color.Black,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (isSubscribed) R.string.channel_subscribed
                                else R.string.channel_subscribe,
                            ),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Text(
            text = title,
            color = Color.White,
            style = LocalTextStyle.current.copy(shadow = OnVideoTextShadow),
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = if (titleCopyEnabled) {
                Modifier
                    .pointerInput(title, onCopyTitle) {
                        detectTapGestures(onLongPress = { copyTitle() })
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
