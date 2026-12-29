package dev.typetype.android.feature.player.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.get
import coil3.BitmapImage
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.url.buildImageUrl

// Sound only: the picture of the video stays, dimmed, and a waveform says the sound is what plays.
// No title and no cover: the page, the bar and fullscreen already name the video, and the buttons sit here.
@Composable
internal fun AudioOnlyPoster(
    thumbnailUrl: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    var palette by remember(thumbnailUrl) { mutableStateOf(AudioOnlyPalette.Default) }
    val context = LocalContext.current
    val serverBaseUrl = LocalServerBaseUrl.current
    val request = remember(context, serverBaseUrl, thumbnailUrl) {
        ImageRequest.Builder(context)
            .data(buildImageUrl(serverBaseUrl, thumbnailUrl))
            .allowHardware(false)
            .build()
    }
    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { success ->
                (success.result.image as? BitmapImage)?.bitmap?.let { palette = it.audioOnlyPalette() }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = PICTURE_VEIL)))
        AudioOnlyWaveform(
            isPlaying = isPlaying,
            palette = palette,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.5f).padding(horizontal = Space.xl),
        )
    }
}

internal data class AudioOnlyPalette(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
) {
    companion object {
        val Default = AudioOnlyPalette(Color(0xFF1D4ED8), Color(0xFF111827), Color(0xFF60A5FA))
    }
}

private fun Bitmap.audioOnlyPalette(): AudioOnlyPalette {
    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0
    repeat(SAMPLE_GRID) { row ->
        repeat(SAMPLE_GRID) { column ->
            val pixel = this[
                ((column + 0.5f) * width / SAMPLE_GRID).toInt().coerceIn(0, width - 1),
                ((row + 0.5f) * height / SAMPLE_GRID).toInt().coerceIn(0, height - 1),
            ]
            red += android.graphics.Color.red(pixel)
            green += android.graphics.Color.green(pixel)
            blue += android.graphics.Color.blue(pixel)
            count += 1
        }
    }
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (red / count).toInt(),
        (green / count).toInt(),
        (blue / count).toInt(),
        hsv,
    )
    hsv[1] = hsv[1].coerceAtLeast(0.58f)
    hsv[2] = hsv[2].coerceIn(0.42f, 0.72f)
    val primary = Color(android.graphics.Color.HSVToColor(hsv))
    val shifted = hsv.copyOf().also { it[0] = (it[0] + 32f) % 360f }
    val highlighted = hsv.copyOf().also { it[2] = 1f }
    return AudioOnlyPalette(
        primary = primary,
        secondary = Color(android.graphics.Color.HSVToColor(shifted)),
        highlight = Color(android.graphics.Color.HSVToColor(highlighted)),
    )
}

private const val SAMPLE_GRID = 6
private const val PICTURE_VEIL = 0.62f
