package dev.typetype.android.feature.player.components

import android.graphics.Bitmap
import android.view.TextureView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.core.ui.theme.LocalTypeTypeAppearance
import dev.typetype.android.domain.preferences.AppearanceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// The room takes the light of the film: a thumbnail-sized copy of the picture, read now and then, colours the page
// under the video. Nothing is fetched for it; the picture is the one already on screen.
@Stable
class PlayerAmbience {
    var light by mutableStateOf(Color.Unspecified)
        internal set
}

val LocalPlayerAmbience = staticCompositionLocalOf<PlayerAmbience?> { null }

@Composable
internal fun PlayerAmbienceSampler(player: Player, surface: TextureView?) {
    val ambience = LocalPlayerAmbience.current ?: return
    LaunchedEffect(player, surface, ambience) {
        surface ?: return@LaunchedEffect
        val copy = Bitmap.createBitmap(SAMPLE_WIDTH, SAMPLE_HEIGHT, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT)
        try {
            while (isActive) {
                val first = !ambience.light.isSpecified
                if (surface.isAvailable && (first || player.isPlaying)) {
                    surface.getBitmap(copy)
                    copy.getPixels(pixels, 0, SAMPLE_WIDTH, 0, 0, SAMPLE_WIDTH, SAMPLE_HEIGHT)
                    averageOf(pixels)?.let { ambience.light = it }
                }
                delay(if (!ambience.light.isSpecified) FIRST_SAMPLE_RETRY_MS else SAMPLE_INTERVAL_MS)
            }
        } finally {
            copy.recycle()
        }
    }
}

// Before the first frame the copy is empty: no light yet, rather than a black one.
private fun averageOf(pixels: IntArray): Color? {
    var red = 0L
    var green = 0L
    var blue = 0L
    var seen = 0
    for (pixel in pixels) {
        if (pixel ushr 24 == 0) continue
        red += pixel shr 16 and 0xFF
        green += pixel shr 8 and 0xFF
        blue += pixel and 0xFF
        seen++
    }
    if (seen == 0) return null
    return Color((red / seen).toInt(), (green / seen).toInt(), (blue / seen).toInt())
}

// The glow a theme can carry: a deep, slightly richer tone on dark pages, a pale wash on light ones, and none in the
// Manga theme, which is ink on paper.
@Composable
internal fun rememberAmbientGlow(ambience: PlayerAmbience): State<Color> {
    val appearance = LocalTypeTypeAppearance.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val light = ambience.light
    val target = if (!light.isSpecified || appearance.isManga) Color.Transparent else light.asGlow(dark)
    return animateColorAsState(
        targetValue = target,
        animationSpec = if (appearance.motion == AppearanceMotion.Off) snap() else tween(SCENE_CHANGE_MS),
        label = "playerAmbientGlow",
    )
}

private fun Color.asGlow(dark: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(), hsv)
    hsv[1] = (hsv[1] * if (dark) 1.5f else 0.7f).coerceAtMost(if (dark) 0.8f else 0.45f)
    hsv[2] = if (dark) hsv[2].coerceIn(0.12f, 0.5f) else hsv[2].coerceIn(0.8f, 0.96f)
    return Color(android.graphics.Color.HSVToColor(hsv)).copy(alpha = if (dark) 0.62f else 0.5f)
}

internal fun Modifier.ambientGlow(glow: () -> Color, strength: () -> Float = { 1f }): Modifier = drawBehind {
    val color = glow()
    val alpha = color.alpha * strength().coerceIn(0f, 1f)
    if (alpha <= 0f) return@drawBehind
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            endY = GLOW_HEIGHT.toPx().coerceAtMost(size.height),
        ),
    )
}

private const val SAMPLE_WIDTH = 16
private const val SAMPLE_HEIGHT = 9
private const val SAMPLE_INTERVAL_MS = 2_500L
private const val FIRST_SAMPLE_RETRY_MS = 300L
private const val SCENE_CHANGE_MS = 1_400
private val GLOW_HEIGHT = 340.dp
