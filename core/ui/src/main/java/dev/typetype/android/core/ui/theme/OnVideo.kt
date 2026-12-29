package dev.typetype.android.core.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

/** The dark disc under a white icon laid over a video, so the icon stays readable on a white picture. */
val OnVideoDisc = Color.Black.copy(alpha = 0.48f)

/** The same care for white words laid over a video. */
val OnVideoTextShadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 1f), blurRadius = 6f)
