package dev.typetype.android.core.ui.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.gif.repeatCount
import coil3.request.ImageRequest
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

val LocalAnimatedStatePlayback = staticCompositionLocalOf { true }

@Composable
fun AnimatedLoader(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
) {
    if (!reactionsPlay) {
        val loading = stringResource(R.string.state_loading)
        WaitingTv(
            channels = emptyList(),
            noSignal = false,
            hole = MaterialTheme.colorScheme.background,
            modifier = modifier.size(size).semantics { contentDescription = loading },
        )
        return
    }
    val ctx = LocalPlatformContext.current
    val repeatCount = if (LocalAnimatedStatePlayback.current) Int.MAX_VALUE else 0
    AsyncImage(
        model = ImageRequest.Builder(ctx)
            .data(rememberReaction(ReactionKind.Loading))
            .repeatCount(repeatCount)
            .build(),
        contentDescription = stringResource(R.string.state_loading),
        modifier = modifier.size(size),
    )
}

@Composable
fun FullScreenLoader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            // The reactions are drawn on black; the TV that stands in for them is drawn on the page.
            .background(if (reactionsPlay) Color.Black else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedLoader(size = 120.dp)
    }
}

// One picture, one sentence, one real button. The sentence says what happened; a second line only when it adds a reason.
// The button is the most useful thing to do next, and going back stays one quiet word under it.
@Composable
fun StreamErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    illustrationRes: Int = rememberReaction(ReactionKind.Error),
    countryCode: String? = null,
    requestId: String? = null,
    onRetry: (() -> Unit)? = null,
    retryLabel: String? = null,
    onBack: (() -> Unit)? = null,
    offline: Boolean = rememberOffline(),
) {
    val ctx = LocalPlatformContext.current
    val repeatCount = if (LocalAnimatedStatePlayback.current) Int.MAX_VALUE else 0
    val flag = countryCode?.let(::countryCodeToFlagEmoji)?.takeIf(String::isNotEmpty)?.plus(" ").orEmpty()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            if (offline) {
                UnpluggedTv(hole = MaterialTheme.colorScheme.background, modifier = Modifier.size(120.dp))
            } else if (!reactionsPlay) {
                SnowTv(hole = MaterialTheme.colorScheme.background, modifier = Modifier.size(120.dp))
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(illustrationRes)
                        .repeatCount(repeatCount)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(Radius.card)),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Text(
                    text = if (message == null) flag + title else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (message != null) {
                    Text(
                        text = flag + message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            val mainAction = onRetry ?: onBack
            if (mainAction != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(onClick = mainAction, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(
                            text = when {
                                onRetry == null -> stringResource(R.string.state_go_back)
                                else -> retryLabel ?: stringResource(R.string.state_retry)
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    if (onRetry != null && onBack != null) {
                        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(
                                text = stringResource(R.string.state_go_back),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            requestId?.let { RequestIdRow(requestId = it) }
        }
    }
}

@Composable
fun AnimatedError(
    message: String,
    modifier: Modifier = Modifier,
    requestId: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    // Without a connection the reason is known: say it, instead of a failure that sounds like the app's fault.
    val offline = rememberOffline()
    if (onRetry != null) RetryWhenBackOnline(offline, onRetry)
    StreamErrorState(
        title = stringResource(if (offline) R.string.player_offline_title else R.string.state_something_went_wrong),
        message = if (offline) stringResource(R.string.state_offline_hint) else message,
        modifier = modifier,
        requestId = requestId,
        onRetry = onRetry,
        offline = offline,
    )
}

private fun countryCodeToFlagEmoji(code: String): String {
    if (code.length != 2) return ""
    val a = code.uppercase()
    val first = 0x1F1E6 + (a[0].code - 'A'.code)
    val second = 0x1F1E6 + (a[1].code - 'A'.code)
    return String(Character.toChars(first)) + String(Character.toChars(second))
}
