package dev.typetype.android.feature.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.url.buildImageUrl

@Composable
fun UploaderCard(
    name: String,
    avatarUrl: String,
    subscriberCount: Long,
    verified: Boolean,
    modifier: Modifier = Modifier,
    isSubscribed: Boolean = false,
    subscriptionInFlight: Boolean = false,
    onCardClick: () -> Unit = {},
    onSubscribeClick: (() -> Unit)? = {},
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onCardClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChannelAvatar(
            avatarUrl = avatarUrl,
            name = name,
            size = 40.dp,
        )
        Spacer(Modifier.width(Space.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (verified) {
                    Spacer(Modifier.width(Space.xs))
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            if (subscriberCount >= 0) {
                Text(
                    text = stringResource(R.string.uploader_subscribers_short, Formats.count(subscriberCount)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onSubscribeClick != null) {
            val onSubscribe = onSubscribeClick
            Spacer(Modifier.width(Space.sm))
            Button(
                onClick = onSubscribe,
                enabled = !subscriptionInFlight,
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSubscribed) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isSubscribed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                ),
                contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
            ) {
                Text(
                    text = stringResource(
                        if (isSubscribed) R.string.channel_subscribed else R.string.channel_subscribe,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
