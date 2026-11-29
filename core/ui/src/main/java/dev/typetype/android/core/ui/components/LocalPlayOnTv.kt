package dev.typetype.android.core.ui.components

import androidx.compose.runtime.compositionLocalOf

val LocalPlayOnTv = compositionLocalOf<((videoUrl: String) -> Unit)?> { null }
