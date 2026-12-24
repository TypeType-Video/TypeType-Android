package dev.typetype.android.feature.channel

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.ui.util.knownCountOrNull
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.channel.Channel

private val BannerAspectRatio = 16f / 6f
private val AvatarSize = 64.dp

@Composable
internal fun ChannelHeader(
    channel: Channel,
    isSubscribed: Boolean,
    subscribeInFlight: Boolean,
    notificationsAvailable: Boolean,
    notificationsEnabled: Boolean,
    notificationsInFlight: Boolean,
    onToggleSubscribe: () -> Unit,
    onToggleNotifications: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        ChannelHeaderContent(
            channel = channel,
            isSubscribed = isSubscribed,
            subscribeInFlight = subscribeInFlight,
            notificationsAvailable = notificationsAvailable,
            notificationsEnabled = notificationsEnabled,
            notificationsInFlight = notificationsInFlight,
            onToggleSubscribe = onToggleSubscribe,
            onToggleNotifications = onToggleNotifications,
            onNavigateBack = onNavigateBack,
            expanded = maxWidth >= 600.dp,
            bannerHeight = if (maxWidth >= 600.dp) 220.dp else maxWidth / BannerAspectRatio,
        )
    }
}

@Composable
private fun ChannelHeaderContent(
    channel: Channel,
    isSubscribed: Boolean,
    subscribeInFlight: Boolean,
    notificationsAvailable: Boolean,
    notificationsEnabled: Boolean,
    notificationsInFlight: Boolean,
    onToggleSubscribe: () -> Unit,
    onToggleNotifications: () -> Unit,
    onNavigateBack: () -> Unit,
    expanded: Boolean,
    bannerHeight: Dp,
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onToggleNotifications()
    }
    val requestNotifications: () -> Unit = {
        val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (notificationsEnabled || notificationsGranted) {
            onToggleNotifications()
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // The identity sits a little on the banner's faded foot, so the picture seems to light the page below it.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (channel.bannerUrl.isNullOrBlank()) 0.dp else -Space.xl),
    ) {
        ChannelBanner(channel.bannerUrl, bannerHeight, onNavigateBack)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.edge).padding(bottom = Space.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            ChannelAvatar(avatarUrl = channel.avatarUrl, name = channel.name, size = if (expanded) 88.dp else AvatarSize)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                ChannelName(channel)
                channel.subscriberCount.knownCountOrNull()?.let { subscriberCount ->
                    Text(
                        text = formatSubscribers(subscriberCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (notificationsAvailable) {
                IconButton(onClick = requestNotifications, enabled = !notificationsInFlight) {
                    Icon(
                        imageVector = if (notificationsEnabled) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Filled.NotificationsOff
                        },
                        contentDescription = stringResource(
                            if (notificationsEnabled) {
                                R.string.channel_notifications_disable
                            } else {
                                R.string.channel_notifications_enable
                            },
                        ),
                    )
                }
            }
            SubscribeButton(isSubscribed = isSubscribed, enabled = !subscribeInFlight, onClick = onToggleSubscribe)
        }
    }
}

/** The banner runs under the status bar to the very top and melts into the page; without one, only the way back remains. */
@Composable
private fun ChannelBanner(bannerUrl: String?, height: Dp, onNavigateBack: () -> Unit) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val page = MaterialTheme.colorScheme.background
    if (bannerUrl.isNullOrBlank()) {
        ChannelBackButton(onNavigateBack, Modifier.padding(top = statusBar))
        return
    }
    Box(modifier = Modifier.fillMaxWidth().height(statusBar + height).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        AsyncImage(
            model = buildImageUrl(serverBaseUrl, bannerUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to page.copy(alpha = 0.55f),
                    0.3f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1f to page,
                ),
            ),
        )
        ChannelBackButton(onNavigateBack, Modifier.padding(top = statusBar))
    }
}

@Composable
internal fun ChannelBackButton(onNavigateBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onNavigateBack,
        modifier = modifier.padding(Space.sm).clip(CircleShape)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.settings_back),
            tint = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ChannelName(channel: Channel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.contentTitle,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (channel.verified) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** The one action of the page: filled with the accent until followed, then quiet with a tick. */
@Composable
private fun SubscribeButton(isSubscribed: Boolean, enabled: Boolean, onClick: () -> Unit) {
    if (isSubscribed) {
        FilledTonalButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = Space.lg)) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.channel_subscribed), modifier = Modifier.padding(start = Space.sm))
        }
    } else {
        Button(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = Space.xl)) {
            Text(stringResource(R.string.channel_subscribe))
        }
    }
}

@Composable
private fun formatSubscribers(count: Long): String = when {
    count >= 1_000 -> stringResource(R.string.uploader_subscribers_short, Formats.count(count))
    else -> pluralStringResource(
        R.plurals.channel_subscribers_count,
        count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        count,
    )
}
