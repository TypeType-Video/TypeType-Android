package dev.typetype.android.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ReactionKind
import dev.typetype.android.core.ui.components.StreamErrorState
import dev.typetype.android.core.ui.components.rememberReaction
import dev.typetype.android.feature.player.error.StreamErrorKind
import dev.typetype.android.feature.player.error.StreamErrorClass
import dev.typetype.android.feature.player.error.openOutsideTypeType

// Asking again cannot change these answers, so the only button left is the way back.
private val FinalKinds = setOf(
    StreamErrorKind.MemberOnly,
    StreamErrorKind.PaidContent,
    StreamErrorKind.GeoRestricted,
    StreamErrorKind.PrivateContent,
    StreamErrorKind.AgeRestricted,
    StreamErrorKind.ContentBlocked,
    StreamErrorKind.ContentUnavailable,
    StreamErrorKind.StreamEnded,
    StreamErrorKind.LiveUnsupported,
    StreamErrorKind.ServerContract,
)

@Composable
fun ErrorState(
    classification: StreamErrorClass,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenLinkedAccounts: () -> Unit,
) {
    val context = LocalContext.current
    val reaction = when (classification.kind) {
        StreamErrorKind.MemberOnly,
        StreamErrorKind.GeoRestricted,
        StreamErrorKind.PaidContent,
        StreamErrorKind.ScheduledPremiere,
        StreamErrorKind.PrivateContent,
        StreamErrorKind.AgeRestricted,
        StreamErrorKind.ContentBlocked,
        -> ReactionKind.MembersOnly
        StreamErrorKind.Generic,
        StreamErrorKind.AuthenticationExpired,
        StreamErrorKind.ContentUnavailable,
        StreamErrorKind.StreamEnded,
        StreamErrorKind.LiveUnsupported,
        StreamErrorKind.NetworkUnavailable,
        StreamErrorKind.SabrInvalidIndex,
        StreamErrorKind.SabrPreparationFailed,
        StreamErrorKind.SabrPreparationTimedOut,
        StreamErrorKind.SabrUnavailable,
        StreamErrorKind.SubtitleInventoryUnavailable,
        StreamErrorKind.ServerContract,
        StreamErrorKind.YouTubeSessionRequired,
        StreamErrorKind.ProviderBlocked,
        StreamErrorKind.RateLimited,
        StreamErrorKind.ServerUnavailable,
        StreamErrorKind.ServerSlow,
        StreamErrorKind.InstanceUnreachable,
        -> ReactionKind.Error
    }
    val displayMessage = when (classification.kind) {
        StreamErrorKind.ContentUnavailable -> stringResource(R.string.error_content_unavailable)
        StreamErrorKind.StreamEnded -> stringResource(R.string.state_stream_ended)
        StreamErrorKind.MemberOnly -> stringResource(R.string.state_member_only_message)
        StreamErrorKind.PaidContent -> stringResource(R.string.video_paid_message)
        StreamErrorKind.ScheduledPremiere -> stringResource(R.string.video_scheduled_message)
        StreamErrorKind.GeoRestricted ->
            classification.rawMessage ?: stringResource(R.string.state_failed_to_load_stream)
        StreamErrorKind.AuthenticationExpired ->
            stringResource(R.string.state_authentication_expired_message)
        StreamErrorKind.YouTubeSessionRequired ->
            stringResource(R.string.state_youtube_session_required_message)
        StreamErrorKind.SabrUnavailable -> stringResource(R.string.state_sabr_unavailable_message)
        StreamErrorKind.SabrInvalidIndex -> stringResource(R.string.state_sabr_invalid_index)
        StreamErrorKind.SabrPreparationFailed ->
            stringResource(R.string.state_sabr_preparation_failed)
        StreamErrorKind.SabrPreparationTimedOut ->
            stringResource(R.string.state_sabr_preparation_timed_out)
        StreamErrorKind.SubtitleInventoryUnavailable ->
            stringResource(R.string.state_subtitle_inventory_unavailable)
        StreamErrorKind.ServerContract -> stringResource(R.string.state_android_playback_incompatible)
        StreamErrorKind.NetworkUnavailable -> stringResource(R.string.state_stream_offline)
        StreamErrorKind.InstanceUnreachable -> stringResource(R.string.state_stream_network_unavailable)
        StreamErrorKind.ServerSlow -> stringResource(R.string.state_stream_server_slow)
        StreamErrorKind.ServerUnavailable -> stringResource(R.string.error_server_unavailable)
        StreamErrorKind.RateLimited -> stringResource(R.string.error_rate_limited)
        StreamErrorKind.ProviderBlocked -> stringResource(R.string.state_stream_provider_blocked)
        StreamErrorKind.PrivateContent -> stringResource(R.string.state_stream_private)
        StreamErrorKind.AgeRestricted -> stringResource(R.string.state_stream_age_restricted)
        StreamErrorKind.ContentBlocked -> stringResource(R.string.state_stream_content_blocked)
        StreamErrorKind.LiveUnsupported -> stringResource(R.string.state_live_playback_unsupported)
        StreamErrorKind.Generic -> stringResource(R.string.state_failed_to_load_stream)
    }
    val reasonTitle = when (classification.kind) {
        StreamErrorKind.MemberOnly -> stringResource(R.string.video_members_only_title)
        StreamErrorKind.PaidContent -> stringResource(R.string.video_paid_title)
        StreamErrorKind.ScheduledPremiere -> stringResource(R.string.video_scheduled_title)
        else -> null
    }
    // A second line only where it adds when, how or why; "Members-only video" already says it all.
    val detail = when (classification.kind) {
        StreamErrorKind.PaidContent, StreamErrorKind.ScheduledPremiere -> displayMessage
        StreamErrorKind.NetworkUnavailable -> stringResource(R.string.state_stream_offline_detail)
        StreamErrorKind.InstanceUnreachable -> stringResource(R.string.state_stream_network_unavailable_detail)
        StreamErrorKind.ServerContract -> stringResource(R.string.state_android_playback_incompatible_detail)
        else -> null
    }
    val youtubeUrl = classification.youtubeUrl
    StreamErrorState(
        title = reasonTitle ?: displayMessage,
        message = detail,
        illustrationRes = rememberReaction(reaction),
        countryCode = classification.countryCode,
        requestId = classification.requestId,
        onRetry = when {
            classification.kind == StreamErrorKind.AuthenticationExpired -> onOpenAccounts
            classification.kind == StreamErrorKind.YouTubeSessionRequired -> onOpenLinkedAccounts
            youtubeUrl != null -> { { context.openOutsideTypeType(youtubeUrl) } }
            classification.kind in FinalKinds -> null
            else -> onRetry
        },
        retryLabel = when {
            classification.kind == StreamErrorKind.AuthenticationExpired ->
                stringResource(R.string.state_open_accounts)
            classification.kind == StreamErrorKind.YouTubeSessionRequired ->
                stringResource(R.string.player_connect_youtube)
            youtubeUrl != null -> stringResource(R.string.player_watch_on_youtube)
            else -> null
        },
        onBack = onNavigateBack,
    )
}
