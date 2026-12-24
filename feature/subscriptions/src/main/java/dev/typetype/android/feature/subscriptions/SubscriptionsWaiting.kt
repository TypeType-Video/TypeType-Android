package dev.typetype.android.feature.subscriptions

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.WaitingChannel
import dev.typetype.android.core.ui.components.WaitingTv
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.feed.FeedWait
import dev.typetype.android.domain.subscriptions.SubscriptionSummary

/** The server goes on when the user leaves: coming back shows how far it is by then. */
@Composable
internal fun SubscriptionsWaiting(wait: FeedWait, channels: List<SubscriptionSummary>) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val shown = remember(channels, serverBaseUrl) {
        channels.filter { it.avatarUrl.isNotBlank() }.ifEmpty { channels }.map { channel ->
            WaitingChannel(channel.name, channel.avatarUrl.ifBlank { null }?.let { buildImageUrl(serverBaseUrl, it) })
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl, vertical = Space.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WaitingTv(shown, wait.held, MaterialTheme.colorScheme.background, Modifier.size(220.dp))
        Text(
            text = if (wait.held) {
                stringResource(R.string.subscriptions_wait_refused_title)
            } else {
                pluralStringResource(R.plurals.subscriptions_wait_title, wait.channels, wait.channels)
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Space.sm).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = when {
                wait.held -> stringResource(R.string.subscriptions_wait_refused)
                wait.secondsLeft > 5 ->
                    pluralStringResource(R.plurals.subscriptions_wait_seconds, wait.secondsLeft, wait.secondsLeft)
                else -> stringResource(R.string.subscriptions_wait_almost)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Space.sm),
        )
    }
}
