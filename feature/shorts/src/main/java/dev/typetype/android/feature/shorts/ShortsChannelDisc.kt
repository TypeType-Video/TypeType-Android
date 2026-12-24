package dev.typetype.android.feature.shorts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.theme.Motion

/** Who made the Short, at the head of the actions: the face opens the channel, the small mark under it follows it. */
@Composable
internal fun ShortsChannelDisc(
    name: String,
    avatarUrl: String?,
    isSubscribed: Boolean,
    inFlight: Boolean,
    onOpenChannel: () -> Unit,
    onToggleSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val open = stringResource(R.string.video_open_channel_accessibility, name)
    val follow = stringResource(if (isSubscribed) R.string.channel_subscribed else R.string.channel_subscribe)
    Box(modifier = modifier.width(56.dp).height(FACE + MARK / 2), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .size(FACE)
                .clip(CircleShape)
                .border(1.5.dp, Color.White, CircleShape)
                .clickable(role = Role.Button, onClick = onOpenChannel)
                .semantics { contentDescription = open },
            contentAlignment = Alignment.Center,
        ) {
            ChannelAvatar(avatarUrl = avatarUrl.orEmpty(), name = name, size = FACE)
        }
        // The mark is the whole target: touches right on the face stay with the face, those around the mark come here.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(MARK)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !inFlight,
                    role = Role.Button,
                    onClick = onToggleSubscription,
                )
                .semantics { contentDescription = follow },
            contentAlignment = Alignment.Center,
        ) {
            val quick = Motion.quick<Float>()
            val fade = Motion.fade<Float>()
            AnimatedContent(
                targetState = if (inFlight) Mark.Busy else if (isSubscribed) Mark.Followed else Mark.Follow,
                transitionSpec = { (scaleIn(quick) + fadeIn(fade)) togetherWith (scaleOut(quick) + fadeOut(fade)) },
                label = "follow",
            ) { mark ->
                Box(
                    modifier = Modifier
                        .size(MARK)
                        .background(if (mark == Mark.Follow) MaterialTheme.colorScheme.primary else FOLLOWED, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when (mark) {
                        Mark.Busy -> CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(12.dp))
                        Mark.Followed -> Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Mark.Follow -> Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private enum class Mark { Follow, Followed, Busy }

private val FACE = 48.dp
private val MARK = 24.dp
private val FOLLOWED = Color(0xFF3A3A40)
