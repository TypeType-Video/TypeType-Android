package dev.typetype.android.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R

fun likeIcon(liked: Boolean): ImageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp

fun dislikeIcon(disliked: Boolean): ImageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown

@Composable
fun likeLabel(liked: Boolean): String =
    stringResource(if (liked) R.string.video_unlike else R.string.video_like)

@Composable
fun dislikeLabel(disliked: Boolean): String =
    stringResource(if (disliked) R.string.video_undislike else R.string.video_dislike)
