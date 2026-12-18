package dev.typetype.android.feature.player.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

/** The like and dislike of the playing video, for the controls that cover the page in fullscreen. */
@Immutable
data class PlayerThumbs(
    val isLiked: Boolean,
    val isDisliked: Boolean,
    val onToggleLike: () -> Unit,
    val onToggleDislike: () -> Unit,
)

val LocalPlayerThumbs = compositionLocalOf<PlayerThumbs?> { null }
