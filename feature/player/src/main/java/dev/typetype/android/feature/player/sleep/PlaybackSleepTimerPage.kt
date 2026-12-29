package dev.typetype.android.feature.player.sleep

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.domain.playback.PlaybackSleepTimerMode
import dev.typetype.android.domain.playback.PlaybackSleepTimerState
import dev.typetype.android.feature.player.components.PlaybackOptionsPageHeader
import dev.typetype.android.feature.player.components.PlaybackOptionsRadioRow

@Composable
internal fun sleepTimerSummary(viewModel: PlaybackSleepTimerViewModel = hiltViewModel()): String {
    val state by viewModel.state.collectAsStateWithLifecycle()
    return state.summary()
}

@Composable
internal fun PlaybackSleepTimerPage(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: PlaybackSleepTimerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { PlaybackOptionsPageHeader(title = stringResource(R.string.sleep_timer_title), onBack = onBack) }
        item {
            PlaybackOptionsRadioRow(
                label = stringResource(R.string.sleep_timer_off),
                selected = !state.isActive,
                onSelect = {
                    viewModel.cancel()
                    onDone()
                },
            )
        }
        items(TIMER_MINUTES) { minutes ->
            val selected = state.mode == PlaybackSleepTimerMode.Timed && state.durationMillis == minutes * 60_000L
            PlaybackOptionsRadioRow(
                label = pluralStringResource(R.plurals.sleep_timer_minutes, minutes, minutes),
                supportingLabel = if (selected) state.summary() else null,
                selected = selected,
                onSelect = {
                    viewModel.start(minutes)
                    onDone()
                },
            )
        }
        item {
            PlaybackOptionsRadioRow(
                label = stringResource(R.string.sleep_timer_end_of_video),
                selected = state.mode == PlaybackSleepTimerMode.EndOfVideo,
                onSelect = {
                    viewModel.stopAtEndOfVideo()
                    onDone()
                },
            )
        }
    }
}

@Composable
internal fun PlaybackSleepTimerState.summary(): String = when (mode) {
    PlaybackSleepTimerMode.Off -> stringResource(R.string.sleep_timer_off)
    PlaybackSleepTimerMode.EndOfVideo -> stringResource(R.string.sleep_timer_end_of_video)
    PlaybackSleepTimerMode.Timed -> stringResource(
        R.string.sleep_timer_remaining,
        formatRemainingTime(remainingMillis),
    )
}

private fun formatRemainingTime(remainingMillis: Long): String {
    val seconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1_000L
    val hours = seconds / 3_600L
    val minutes = seconds % 3_600L / 60L
    val remainingSeconds = seconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    } else {
        "%d:%02d".format(minutes, remainingSeconds)
    }
}

private val TIMER_MINUTES = listOf(15, 30, 45, 60, 90)
