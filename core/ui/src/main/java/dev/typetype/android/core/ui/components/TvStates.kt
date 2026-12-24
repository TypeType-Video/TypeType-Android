package dev.typetype.android.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale

private val Bars = listOf(
    Color(0xFFEDEDED), Color(0xFFE8D44D), Color(0xFF4FC3D9), Color(0xFF4ADE80),
    Color(0xFFD96BC9), Color(0xFFEF4444), Color(0xFF4F6BD9),
)
private val Greys = listOf(Color(0xFF050506), Color(0xFF55555A), Color(0xFFA8A8AD), Color(0xFFEDEDED))
private const val SCREEN_LEFT = 37f
private const val SCREEN_TOP = 77f
private const val SCREEN_WIDTH = 111f
private const val SCREEN_HEIGHT = 127f
private const val BARS_HEIGHT = 92f

// Nothing to show: the test card channels broadcast when the programme is over.
@Composable
fun TestCardTv(hole: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        scale(size.width / TV_VIEWPORT, pivot = Offset.Zero) {
            stripes(Bars, SCREEN_TOP, BARS_HEIGHT)
            stripes(Greys, SCREEN_TOP + BARS_HEIGHT, SCREEN_HEIGHT - BARS_HEIGHT)
            television(tilt = 0f, knob = 0f, hole = hole)
        }
    }
}

// Something broke: the picture is gone and the set looks for a signal.
@Composable
fun SnowTv(hole: Color, modifier: Modifier = Modifier) {
    WaitingTv(channels = emptyList(), noSignal = true, hole = hole, modifier = modifier)
}

// No connection: the screen is off, the antenna hangs, the plug lies on the floor.
@Composable
fun UnpluggedTv(hole: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        scale(size.width / TV_VIEWPORT, pivot = Offset.Zero) {
            drawRect(TvScreen, Offset(SCREEN_LEFT, SCREEN_TOP), Size(SCREEN_WIDTH, SCREEN_HEIGHT))
            drawCircle(Color.White.copy(alpha = 0.55f), 3f, Offset(92f, 140f))
            television(tilt = -16f, knob = 0f, hole = hole)
            cable()
        }
    }
}

private fun DrawScope.stripes(colors: List<Color>, top: Float, height: Float) {
    val width = SCREEN_WIDTH / colors.size
    colors.forEachIndexed { index, color ->
        // One unit of overlap keeps a hairline of background from showing between two stripes.
        drawRect(color, Offset(SCREEN_LEFT + index * width, top), Size(width + 1f, height))
    }
}

private fun DrawScope.cable() {
    val cable = Path().apply {
        moveTo(104f, 215f)
        cubicTo(104f, 252f, 70f, 222f, 56f, 240f)
    }
    drawPath(cable, TvRed, style = Stroke(9f, cap = StrokeCap.Round))
    rotate(-30f, Offset(48f, 242f)) {
        drawRoundRect(TvRed, Offset(30f, 233f), Size(24f, 18f), CornerRadius(5f))
        drawLine(TvRed, Offset(30f, 238f), Offset(18f, 238f), 5f, StrokeCap.Round)
        drawLine(TvRed, Offset(30f, 246f), Offset(18f, 246f), 5f, StrokeCap.Round)
    }
}
