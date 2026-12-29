package dev.typetype.android.feature.settings.player

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.DropdownRow
import dev.typetype.android.core.ui.components.SettingsSectionHeader
import dev.typetype.android.core.ui.components.SwitchRow
import dev.typetype.android.domain.preferences.AV1_CODEC_KEY
import dev.typetype.android.domain.preferences.H264_CODEC_KEY
import dev.typetype.android.domain.preferences.PLAYBACK_MOBILE_QUALITY_OPTIONS
import dev.typetype.android.domain.preferences.PLAYBACK_QUALITY_OPTIONS
import dev.typetype.android.domain.preferences.RECOMMENDED_CODEC_KEY
import dev.typetype.android.domain.preferences.VP9_CODEC_KEY

/** What happens when a video opens, how good it looks, and what plays after it: three short groups. */
internal fun LazyListScope.playerPlaybackSettingsItems(
    state: PlayerSettingsState,
    onAction: (PlayerSettingsAction) -> Unit,
) {
    item { SettingsSectionHeader(stringResource(R.string.settings_player_section_playback)) }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_autoplay_on_open),
                subtitle = stringResource(R.string.settings_player_autoplay_on_open_subtitle),
                checked = state.autoplayOnOpen,
                onCheckedChange = { onAction(PlayerSettingsAction.SetAutoplayOnOpen(it)) },
            )
        }
        item {
            DropdownRow(
                title = stringResource(R.string.settings_player_default_speed),
                subtitle = stringResource(R.string.settings_player_default_speed_subtitle),
                options = PLAYBACK_SPEED_OPTIONS.map { speed ->
                    speed.toString() to "${speed}x"
                },
                selectedKey = state.defaultPlaybackSpeed.toString(),
                onSelect = {
                    onAction(PlayerSettingsAction.SetDefaultPlaybackSpeed(it.toDouble()))
                },
            )
        }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_audio_only),
                subtitle = stringResource(R.string.settings_player_audio_only_subtitle),
                checked = state.audioOnlyPlayback,
                onCheckedChange = {
                    onAction(PlayerSettingsAction.SetAudioOnlyPlayback(it))
                },
            )
        }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_pause_in_background),
                subtitle = null,
                checked = state.pauseInBackgroundEnabled,
                onCheckedChange = { onAction(PlayerSettingsAction.SetPauseInBackground(it)) },
            )
        }
    item { SettingsSectionHeader(stringResource(R.string.settings_player_section_quality)) }
        item {
            DropdownRow(
                title = stringResource(R.string.settings_player_default_quality),
                subtitle = stringResource(R.string.settings_player_default_quality_subtitle),
                options = PLAYBACK_QUALITY_OPTIONS.map { quality ->
                    quality to if (quality == "auto") {
                        stringResource(R.string.playback_options_auto)
                    } else {
                        quality
                    }
                },
                selectedKey = state.defaultQuality,
                onSelect = { onAction(PlayerSettingsAction.SetDefaultQuality(it)) },
            )
        }
        item {
            DropdownRow(
                title = stringResource(R.string.settings_player_mobile_quality),
                subtitle = stringResource(R.string.settings_player_mobile_quality_subtitle),
                options = PLAYBACK_MOBILE_QUALITY_OPTIONS.map { it to it },
                selectedKey = state.mobileDataQuality,
                onSelect = {
                    onAction(PlayerSettingsAction.SetMobileDataQuality(it))
                },
            )
        }
        item {
            DropdownRow(
                title = stringResource(R.string.settings_player_default_codec),
                subtitle = stringResource(R.string.settings_player_default_codec_subtitle),
                options = codecOptions(),
                selectedKey = state.preferredCodec,
                onSelect = { onAction(PlayerSettingsAction.SetPreferredCodec(it)) },
            )
        }
    item { SettingsSectionHeader(stringResource(R.string.settings_player_section_up_next)) }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_autoplay),
                subtitle = null,
                checked = state.autoplayEnabled,
                onCheckedChange = { onAction(PlayerSettingsAction.SetAutoplay(it)) },
            )
        }
        item {
            DropdownRow(
                title = stringResource(R.string.settings_player_autoplay_countdown),
                subtitle = stringResource(
                    R.string.settings_player_autoplay_countdown_subtitle,
                ),
                options = AUTOPLAY_COUNTDOWN_OPTIONS.map {
                    it.toString() to if (it == 0) {
                        stringResource(R.string.settings_player_autoplay_immediate)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_player_autoplay_seconds,
                            it,
                            it,
                        )
                    }
                },
                selectedKey = state.autoplayCountdownSeconds.toString(),
                onSelect = {
                    onAction(PlayerSettingsAction.SetAutoplayCountdown(it.toInt()))
                },
                enabled = state.autoplayEnabled,
            )
        }
        item {
            SwitchRow(
                title = stringResource(
                    R.string.settings_player_skip_playlist_autoplay_screen,
                ),
                subtitle = stringResource(
                    R.string.settings_player_skip_playlist_autoplay_screen_subtitle,
                ),
                checked = state.skipPlaylistAutoplayScreen,
                onCheckedChange = {
                    onAction(PlayerSettingsAction.SetSkipPlaylistAutoplayScreen(it))
                },
            )
        }
        if (state.supportsShortsAutoAdvance) {
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_player_shorts_auto_advance),
                    subtitle = stringResource(R.string.settings_player_shorts_auto_advance_subtitle),
                    checked = state.shortsAutoAdvance,
                    onCheckedChange = { onAction(PlayerSettingsAction.SetShortsAutoAdvance(it)) },
                )
            }
        }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_hide_upcoming_playlist),
                subtitle = stringResource(R.string.settings_player_hide_upcoming_playlist_subtitle),
                checked = state.hideUpcomingPlaylistVideos,
                onCheckedChange = {
                    onAction(PlayerSettingsAction.SetHideUpcomingPlaylistVideos(it))
                },
            )
        }
}

internal fun LazyListScope.playerCommentSettingsItems(
    state: PlayerSettingsState,
    onAction: (PlayerSettingsAction) -> Unit,
) {
    item { SettingsSectionHeader(stringResource(R.string.comments_title)) }
        item {
            SwitchRow(
                title = stringResource(R.string.settings_player_comment_gifs_animated),
                subtitle = stringResource(R.string.settings_player_comment_gifs_animated_subtitle),
                checked = state.commentGifsAnimated,
                onCheckedChange = { onAction(PlayerSettingsAction.SetCommentGifsAnimated(it)) },
            )
        }
}

@Composable
private fun codecOptions() = listOf(
    RECOMMENDED_CODEC_KEY to stringResource(R.string.playback_options_smart),
    AV1_CODEC_KEY to stringResource(R.string.playback_options_codec_av1),
    VP9_CODEC_KEY to stringResource(R.string.playback_options_codec_vp9),
    H264_CODEC_KEY to stringResource(R.string.playback_options_codec_h264),
)

private val AUTOPLAY_COUNTDOWN_OPTIONS = listOf(0, 5, 10, 15, 30, 60)
private val PLAYBACK_SPEED_OPTIONS = listOf(0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 2.5, 3.0, 4.0)
