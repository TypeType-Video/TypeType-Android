package dev.typetype.android.core.ui.components

import androidx.compose.runtime.compositionLocalOf

// Opens the phone remote to play a video on a TV of the account; null when the account cannot reach TVs (a guest).
val LocalPlayOnTv = compositionLocalOf<((videoUrl: String) -> Unit)?> { null }
