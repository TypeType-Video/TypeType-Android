package dev.typetype.android.feature.shorts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import dev.typetype.android.core.ui.components.tallSheetFraction
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

/** How far the picture of a Short has stepped aside for its comments: 0 fills the screen, 1 sits whole above the sheet. */
@Composable
internal fun rememberStepAside(aside: Boolean): State<Float> =
    animateFloatAsState(if (aside) 1f else 0f, Motion.natural(), label = "stepAside")

// The comments take most of the screen from the bottom. The picture does not hide under them: it shrinks into what is
// left above the sheet and keeps playing there, whole.
@Composable
internal fun Modifier.steppedAside(progress: () -> Float): Modifier {
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.getTop(density).toFloat()
    val gap = with(density) { Space.md.toPx() }
    val corner = with(density) { Radius.card.toPx() }
    val left = 1f - tallSheetFraction()
    return graphicsLayer {
        val by = progress()
        if (by <= 0f) return@graphicsLayer
        val room = size.height * left - top - gap * 2
        val fit = (room / size.height).coerceIn(MIN_FIT, 1f)
        val scale = 1f + (fit - 1f) * by
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0f)
        translationY = (top + gap) * by
        clip = true
        shape = RoundedCornerShape(corner * by / scale)
    }
}

private const val MIN_FIT = 0.12f
