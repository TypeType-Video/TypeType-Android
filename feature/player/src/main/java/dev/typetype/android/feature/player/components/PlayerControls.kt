package dev.typetype.android.feature.player.components

import kotlin.math.roundToInt
import android.content.res.Configuration
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import dev.typetype.android.feature.player.state.ResizeMode
import androidx.compose.runtime.MutableState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.SpeakerNotesOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.stream.Chapter
import dev.typetype.android.domain.stream.SponsorBlockSegment
import dev.typetype.android.domain.stream.StreamStoryboard
import dev.typetype.android.feature.player.LocalPlayerTvAction
import dev.typetype.android.feature.player.PlayerNavigationControls
import dev.typetype.android.feature.player.twitch.LiveDelayPill
import dev.typetype.android.feature.player.twitch.LiveStatsPanel
import dev.typetype.android.feature.player.twitch.LocalTwitchPlayerChrome
import dev.typetype.android.feature.player.twitch.TwitchPlayerChrome

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun PlayerControls(
    player: Player,
    modifier: Modifier = Modifier,
    storyboard: StreamStoryboard? = null,
    title: String,
    onNavigateBack: () -> Unit,
    onOpenOptions: () -> Unit = {},
    onOpenChapters: () -> Unit = {},
    pictureSize: MutableState<ResizeMode>? = null,
    onEnterPip: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    isFullscreen: Boolean = false,
    isPipAvailable: Boolean = false,
    chapters: List<Chapter> = emptyList(),
    sponsorBlockSegments: List<SponsorBlockSegment> = emptyList(),
    seekPreviewPositionMs: Long? = null,
    timelineScrubbing: Boolean = false,
    onTimelineScrubbingChange: (Boolean) -> Unit = {},
    navigation: PlayerNavigationControls = PlayerNavigationControls.Disabled,
) {
    BoxWithConstraints(modifier = modifier) {
        val compactControls = !isFullscreen && maxHeight < COMPACT_CONTROLS_HEIGHT
        val expandedControls = useExpandedPlayerControls(
            LocalConfiguration.current.smallestScreenWidthDp, maxWidth.value, maxHeight.value,
        )
        // One veil instead of a dark disc behind every button: light where the picture is watched, denser at the
        // bottom where the time and the bar are read.
        Box(Modifier.fillMaxSize().background(CONTROLS_VEIL))
        var bottomHeight by remember { mutableIntStateOf(0) }
        var topHeight by remember { mutableIntStateOf(0) }
        val live = LocalTwitchPlayerChrome.current?.takeIf { it.live }
        if (!timelineScrubbing) {
            PlayerTopBar(
                title = title,
                onNavigateBack = onNavigateBack,
                onOpenOptions = onOpenOptions,
                onOpenChapters = onOpenChapters.takeIf { chapters.isNotEmpty() },
                // A narrow fullscreen has no room for both; the picture size is also in the options.
                pictureSize = pictureSize.takeIf { LocalPlayerTvAction.current == null || maxWidth >= FULL_TOP_BAR_MIN_WIDTH },
                onEnterPip = onEnterPip,
                isFullscreen = isFullscreen,
                isPipAvailable = isPipAvailable,
                compact = compactControls,
                expanded = expandedControls,
                status = { live?.let { LiveDelayPill(player, it) } },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { topHeight = it.height }
                    .testTag(PLAYER_TOP_CONTROLS_TAG)
                    .then(
                        if (isFullscreen) {
                            Modifier.windowInsetsPadding(
                                WindowInsets.displayCutout.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                                ),
                            ).padding(top = Space.xs)
                        } else {
                            Modifier
                        },
                    ),
            )
            PlayerCenterControls(
                player = player,
                expanded = expandedControls,
                isFullscreen = isFullscreen,
                wide = maxWidth >= WIDE_ROW_MIN_WIDTH,
                compact = compactControls,
                navigation = navigation,
                // Centred on the picture; on a small player it rises just enough to stay clear of the bottom row.
                modifier = Modifier.align(Alignment.Center)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val centred = ((constraints.maxHeight - placeable.height) / 2f).roundToInt()
                        val lift = (centred + placeable.height + bottomHeight - constraints.maxHeight).coerceAtLeast(0)
                        layout(placeable.width, placeable.height) { placeable.place(0, -lift) }
                    }
                    .testTag(PLAYER_CENTER_CONTROLS_TAG),
            )
            if (live?.statsOpen == true) {
                LiveStatsPanel(
                    player = player,
                    onClose = { live.statsOpen = false },
                    modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(0, topHeight) }.padding(end = Space.md),
                )
            }
        }
        BottomBar(
            player = player,
            storyboard = storyboard,
            sponsorBlockSegments = sponsorBlockSegments,
            chapters = chapters,
            onOpenChapters = onOpenChapters,
            seekPreviewPositionMs = seekPreviewPositionMs,
            timelineScrubbing = timelineScrubbing,
            onTimelineScrubbingChange = onTimelineScrubbingChange,
            isFullscreen = isFullscreen,
            compact = compactControls,
            expanded = expandedControls,
            onToggleFullscreen = onToggleFullscreen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomHeight = it.height }
                .testTag(PLAYER_BOTTOM_CONTROLS_TAG)
                .padding(
                    horizontal = if (isFullscreen) Space.md else 0.dp,
                    vertical = if (isFullscreen) Space.sm else 0.dp,
                ),
        )
    }
}

@Composable
private fun BottomBar(
    player: Player,
    storyboard: StreamStoryboard?,
    sponsorBlockSegments: List<SponsorBlockSegment>,
    chapters: List<Chapter>,
    onOpenChapters: () -> Unit,
    seekPreviewPositionMs: Long?,
    timelineScrubbing: Boolean,
    onTimelineScrubbingChange: (Boolean) -> Unit,
    isFullscreen: Boolean,
    compact: Boolean,
    expanded: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = when {
        expanded -> 64.dp
        isFullscreen -> 48.dp
        compact -> 32.dp
        else -> 48.dp
    }
    PlayerTimeBar(
        player = player,
        storyboard = storyboard,
        segments = sponsorBlockSegments,
        chapters = chapters,
        previewPositionMs = seekPreviewPositionMs,
        compact = compact,
        expanded = expanded,
        fullscreen = isFullscreen,
        onScrubbingChange = onTimelineScrubbingChange,
        onOpenChapters = onOpenChapters,
        modifier = modifier,
    ) {
        if (timelineScrubbing) {
            Spacer(Modifier.size(buttonSize))
        } else {
            LocalTwitchPlayerChrome.current?.takeIf { isFullscreen && LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE }?.let { ChatToggle(it, buttonSize) }
            IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(buttonSize)) {
                Icon(
                    painter = painterResource(
                        if (isFullscreen) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen,
                    ),
                    contentDescription = stringResource(R.string.player_fullscreen),
                    tint = Color.White,
                    modifier = Modifier.size(if (expanded) 36.dp else 24.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatToggle(chrome: TwitchPlayerChrome, size: Dp) {
    IconButton(onClick = chrome.onToggleChat, modifier = Modifier.size(size)) {
        Icon(
            imageVector = if (chrome.chatShown) Icons.Outlined.SpeakerNotesOff else Icons.AutoMirrored.Outlined.Chat,
            contentDescription = stringResource(if (chrome.chatShown) R.string.player_chat_hide else R.string.player_chat_show),
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

internal const val PLAYER_TOP_CONTROLS_TAG = "player_top_controls"
internal const val PLAYER_CENTER_CONTROLS_TAG = "player_center_controls"
internal const val PLAYER_BOTTOM_CONTROLS_TAG = "player_bottom_controls"
internal const val PLAYER_CONTROLS_VIEWPORT_TAG = "player_controls_viewport"
private val COMPACT_CONTROLS_HEIGHT = 180.dp
private val FULL_TOP_BAR_MIN_WIDTH = 400.dp
private val CONTROLS_VEIL = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.36f),
    0.5f to Color.Black.copy(alpha = 0.26f),
    1f to Color.Black.copy(alpha = 0.66f),
)
