package dev.typetype.android.feature.settings

import androidx.compose.ui.graphics.vector.ImageVector
import dev.typetype.android.R

internal data class SettingsEntry(
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

internal data class SettingsGroup(val titleRes: Int, val entries: List<SettingsEntry>)

/**
 * The settings found inside each page, by the title of the page. The search reads it to lead to a page from the name
 * of a setting; a setting missing here is still on its page, it is only found by the name of the page.
 */
internal val settingsInsidePages: Map<Int, List<Int>> = mapOf(
    R.string.accounts_title to listOf(
        R.string.accounts_add_instance,
        R.string.account_profiles_title,
        R.string.device_link_title,
    ),
    R.string.settings_profile_title to listOf(
        R.string.settings_profile_custom_avatar_action,
        R.string.settings_profile_bio_label,
        R.string.settings_profile_account_email,
        R.string.reset_password_title,
    ),
    R.string.linked_accounts_title to listOf(
        R.string.linked_accounts_youtube,
        R.string.linked_accounts_bilibili,
        R.string.linked_accounts_twitch,
    ),
    R.string.settings_appearance_title to listOf(
        R.string.appearance_style,
        R.string.appearance_manga,
        R.string.appearance_theme,
        R.string.settings_appearance_accent_color,
        R.string.appearance_mode,
        R.string.appearance_amoled,
        R.string.appearance_typography,
        R.string.appearance_motion,
        R.string.appearance_thumbnails,
        R.string.tab_library,
    ),
    R.string.settings_content_title to listOf(
        R.string.settings_content_landing_page,
        R.string.settings_content_dearrow,
        R.string.settings_content_dearrow_titles,
        R.string.settings_content_dearrow_thumbnails,
        R.string.settings_content_hide_continue,
        R.string.settings_content_hide_recommendations,
        R.string.settings_content_hide_music,
        R.string.settings_content_hide_related,
        R.string.settings_content_hide_end_screens,
        R.string.settings_content_hide_comments,
        R.string.settings_content_hide_shorts,
        R.string.settings_content_hide_members_only,
        R.string.settings_content_hide_subscription_lives,
        R.string.settings_content_hide_watched_subscriptions,
        R.string.settings_watched_threshold,
    ),
    R.string.settings_player_title to listOf(
        R.string.settings_seekbar_icon_title,
        R.string.settings_player_autoplay_on_open,
        R.string.settings_player_autoplay,
        R.string.settings_player_autoplay_countdown,
        R.string.settings_player_skip_playlist_autoplay_screen,
        R.string.settings_player_shorts_auto_advance,
        R.string.settings_player_hide_upcoming_playlist,
        R.string.settings_player_audio_only,
        R.string.settings_player_default_codec,
        R.string.settings_player_default_quality,
        R.string.settings_player_mobile_quality,
        R.string.settings_player_default_speed,
        R.string.settings_player_pause_in_background,
        R.string.settings_player_comment_gifs_animated,
        R.string.settings_section_default_service,
        R.string.settings_player_double_tap_seek,
        R.string.settings_player_long_press_speed,
        R.string.settings_player_swipe_seek,
        R.string.settings_player_swipe_brightness_volume,
        R.string.settings_player_accessible_controls,
        R.string.settings_player_audio_language,
        R.string.settings_player_prefer_original,
        R.string.settings_player_section_subtitles,
        R.string.settings_player_subtitles_enabled,
        R.string.settings_player_subtitle_language,
        R.string.settings_player_caption_appearance,
        R.string.settings_player_caption_size,
        R.string.settings_player_caption_font,
        R.string.settings_player_danmaku_enabled,
        R.string.settings_player_section_sponsorblock,
    ),
    R.string.settings_push_title to listOf(
        R.string.push_channels_title,
        R.string.settings_twitch_lives_title,
    ),
    R.string.settings_privacy_title to listOf(
        R.string.settings_privacy_active_sessions,
        R.string.settings_privacy_device_name,
        R.string.settings_privacy_watch_history_tracking,
        R.string.settings_privacy_watch_history,
        R.string.settings_privacy_search_history,
        R.string.settings_privacy_subscriptions,
    ),
    R.string.settings_blocked_title to listOf(
        R.string.settings_blocked_section_keywords,
        R.string.settings_blocked_section_channels,
        R.string.settings_blocked_section_videos,
    ),
    R.string.updates_title to listOf(R.string.updates_channel_label, R.string.updates_check),
    R.string.settings_about_title to listOf(
        R.string.about_license,
        R.string.settings_licenses_title,
        R.string.about_section_versions,
    ),
)
