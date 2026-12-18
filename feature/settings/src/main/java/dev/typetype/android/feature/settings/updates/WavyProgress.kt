package dev.typetype.android.feature.settings.updates

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// The fraction and the phase are read while drawing: the bar moves without composing the sheet again.
@Composable
internal fun WavyProgress(fraction: () -> Float, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val path = remember { Path() }
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(WAVE_MILLIS, easing = LinearEasing)),
        label = "wave-phase",
    )
    Canvas(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .graphicsLayer { scaleX = if (mirrored) -1f else 1f }
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction(), 0f..1f) },
    ) {
        val stroke = 4.dp.toPx()
        val radius = stroke / 2
        val middle = size.height / 2
        val width = size.width - stroke
        val end = radius + width * fraction().coerceIn(0f, 1f)
        val trackStart = if (end > radius) end + stroke + GAP.toPx() else radius
        if (trackStart < size.width - radius) {
            drawLine(track, Offset(trackStart, middle), Offset(size.width - radius, middle), stroke, StrokeCap.Round)
        }
        if (end <= radius) return@Canvas
        val length = WAVE_LENGTH.toPx()
        val height = (size.height - stroke) / 2
        path.rewind()
        var x = radius
        while (x < end) {
            path.waveTo(x, middle, length, height, phase, start = x == radius)
            x += STEP_PX
        }
        path.waveTo(end, middle, length, height, phase, start = false)
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

private fun Path.waveTo(x: Float, middle: Float, length: Float, height: Float, phase: Float, start: Boolean) {
    val y = middle + height * sin(2 * PI * (x / length - phase)).toFloat()
    if (start) moveTo(x, y) else lineTo(x, y)
}

private val WAVE_LENGTH = 40.dp
private val GAP = 4.dp
private const val STEP_PX = 3f
private const val WAVE_MILLIS = 1_200
