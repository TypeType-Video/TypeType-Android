package dev.typetype.android.core.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.random.Random
import kotlinx.coroutines.delay

data class WaitingChannel(val name: String, val avatarUrl: String?)

private const val ZAP_MILLIS = 1_100L
private const val SNOW_MILLIS = 60L
private const val SNOW_BURST = 3
private const val SNOW_FRAMES = 4
private const val SNOW_WIDTH = 64
private const val SNOW_HEIGHT = 72
internal const val TV_VIEWPORT = 256f
private const val LINE = 13f
internal val TvRed = Color(0xFFEF4444)
internal val TvScreen = Color(0xFF050506)
private val ChannelGreen = Color(0xFF4ADE80)

// The TypeType logo as a working TV: it zaps through the channels, or looks for a signal when there is none.
@Composable
fun WaitingTv(channels: List<WaitingChannel>, noSignal: Boolean, hole: Color, modifier: Modifier = Modifier) {
    var turn by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(ZAP_MILLIS)
            turn++
        }
    }
    val motion = spring<Float>(dampingRatio = 0.45f, stiffness = 180f)
    val tilt = animateFloatAsState(if (noSignal) turn * 47 % 37 - 18f else turn * 37 % 9 - 4f, motion, label = "antenna")
    val knob = animateFloatAsState(if (noSignal) 0f else turn * 45f, motion, label = "knob")
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val unit = maxWidth / TV_VIEWPORT
        Box(Modifier.offset(unit * 37, unit * 77).size(unit * 111, unit * 127).clipToBounds().background(TvScreen)) {
            if (!noSignal && channels.isNotEmpty()) {
                val position = turn % channels.size
                // The next picture loads under the one on screen.
                ChannelPicture(channels[(position + 1) % channels.size], unit)
                ChannelPicture(channels[position], unit)
                BasicText(
                    (position + 1).toString().padStart(2, '0'),
                    Modifier.align(Alignment.TopEnd).padding(horizontal = unit * 6, vertical = unit * 2),
                    TextStyle(
                        ChannelGreen, (unit.value * 20).sp, FontWeight.Bold, fontFamily = FontFamily.Monospace,
                        shadow = Shadow(Color.Black, blurRadius = 6f),
                    ),
                )
            }
            Snow(turn, noSignal)
        }
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / TV_VIEWPORT, pivot = Offset.Zero) { television(tilt.value, knob.value, hole) }
        }
    }
}

@Composable
private fun ChannelPicture(channel: WaitingChannel, unit: Dp) {
    Box(Modifier.fillMaxSize().background(TvRed), contentAlignment = Alignment.Center) {
        BasicText(channel.name.trim().take(1).uppercase(), style = TextStyle(Color.White, (unit.value * 48).sp, FontWeight.Bold))
        AsyncImage(channel.avatarUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

// A burst when the channel changes, or all the time without a signal. Read only while drawing: nothing recomposes.
@Composable
private fun Snow(turn: Int, noSignal: Boolean) {
    val frames = remember { List(SNOW_FRAMES) { snow() } }
    var frame by remember { mutableIntStateOf(-1) }
    LaunchedEffect(if (noSignal) 0 else turn, noSignal) {
        val still = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        if (still) {
            frame = if (noSignal) 0 else -1
            return@LaunchedEffect
        }
        var left = if (noSignal) Int.MAX_VALUE else SNOW_BURST
        while (left-- > 0) {
            frame = (frame + 1) % SNOW_FRAMES
            delay(SNOW_MILLIS)
        }
        frame = -1
    }
    Canvas(Modifier.fillMaxSize()) {
        frames.getOrNull(frame)?.let {
            drawImage(it, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
        }
    }
}

private fun snow(): ImageBitmap {
    val pixels = IntArray(SNOW_WIDTH * SNOW_HEIGHT) {
        val grey = Random.nextInt(210)
        android.graphics.Color.rgb(grey, grey, grey)
    }
    return Bitmap.createBitmap(pixels, SNOW_WIDTH, SNOW_HEIGHT, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal fun DrawScope.television(tilt: Float, knob: Float, hole: Color) {
    val red = TvRed
    rotate(tilt, Offset(128f, 72f)) {
        drawLine(red, Offset(80f, 24f), Offset(128f, 72f), LINE, StrokeCap.Round)
        drawLine(red, Offset(176f, 24f), Offset(128f, 72f), LINE, StrokeCap.Round)
    }
    drawRoundRect(red, Offset(32f, 72f), Size(192f, 136f), CornerRadius(8f), Stroke(LINE))
    drawLine(red, Offset(152f, 72f), Offset(152f, 208f), LINE)
    knob(116f, knob, red, hole)
    knob(164f, -knob / 3, red, hole)
}

private fun DrawScope.knob(y: Float, degrees: Float, red: Color, hole: Color) {
    drawCircle(red, 14f, Offset(188f, y))
    rotate(degrees, Offset(188f, y)) { drawLine(hole, Offset(188f, y - 4f), Offset(188f, y - 10f), 5f, StrokeCap.Round) }
}
