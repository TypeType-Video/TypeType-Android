package dev.typetype.android.feature.player.components

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.media3.common.Player
import kotlin.math.roundToInt

private val DEFAULT_ASPECT_RATIO = Rational(16, 9)

// Android refuses a floating window narrower than 1:2.39 or wider than 2.39:1.
private const val WIDEST_PIP_SHAPE = 2.39f
private const val DEFAULT_PIP_SHAPE = 16f / 9f

internal fun pipShape(width: Int, height: Int, pixelWidthHeightRatio: Float): Float {
    val shownWidth = width * pixelWidthHeightRatio
    if (shownWidth <= 0f || height <= 0) return DEFAULT_PIP_SHAPE
    return (shownWidth / height).coerceIn(1f / WIDEST_PIP_SHAPE, WIDEST_PIP_SHAPE)
}

/**
 * Where the picture really is inside its place. The system only grows the floating window out of the video when
 * the rectangle it is given has the shape of that window; with the whole place it fell back to shrinking the page
 * and showing the app icon.
 */
internal fun pictureWithin(place: Rect, shape: Float): Rect {
    val width = place.width()
    val height = place.height()
    return if (width > height * shape) {
        val fitted = (height * shape).roundToInt()
        val left = place.left + (width - fitted) / 2
        Rect(left, place.top, left + fitted, place.bottom)
    } else {
        val fitted = (width / shape).roundToInt()
        val top = place.top + (height - fitted) / 2
        Rect(place.left, top, place.right, top + fitted)
    }
}

/** The floating window takes the shape of the video, so a tall video is not a strip between two black bands. */
internal fun Player.pipAspectRatio(): Rational {
    val size = videoSize
    return Rational((pipShape(size.width, size.height, size.pixelWidthHeightRatio) * 1000).roundToInt(), 1000)
}

const val PIP_ACTION_AUDIO_ONLY = "dev.typetype.android.PIP_AUDIO_ONLY"
const val PIP_ACTION_PLAY_PAUSE = "dev.typetype.android.PIP_PLAY_PAUSE"
internal const val PIP_REQUEST_AUDIO_ONLY = 1010
internal const val PIP_REQUEST_PLAY_PAUSE = 1011

@Composable
fun rememberIsInPipMode(): State<Boolean> {
    val activity = LocalActivity.current as? ComponentActivity
    val state = remember(activity) {
        mutableStateOf(isInPictureInPictureMode(activity))
    }
    DisposableEffect(activity) {
        if (activity == null) {
            onDispose { }
        } else {
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                state.value = info.isInPictureInPictureMode
            }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
        }
    }
    return state
}

fun enterPictureInPicture(
    activity: Activity?,
    aspectRatio: Rational = DEFAULT_ASPECT_RATIO,
    isPlaying: Boolean = false,
    audioOnlyAvailable: Boolean = false,
    sourceRect: Rect? = null,
) {
    val host = activity ?: return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    if (!supportsPictureInPicture(host)) return
    PictureInPictureApi26.enter(
        host,
        aspectRatio,
        isPlaying,
        audioOnlyAvailable,
        sourceRect,
    )
}

fun applyAutoEnterPipParams(
    activity: Activity?,
    autoEnter: Boolean,
    aspectRatio: Rational = DEFAULT_ASPECT_RATIO,
    isPlaying: Boolean = false,
    audioOnlyAvailable: Boolean = false,
    sourceRect: Rect? = null,
) {
    val host = activity ?: return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    if (!supportsPictureInPicture(host)) return
    PictureInPictureApi26.apply(
        host,
        aspectRatio,
        autoEnter,
        isPlaying,
        audioOnlyAvailable,
        sourceRect,
    )
}

fun updatePictureInPicturePlaybackAction(
    activity: Activity?,
    isPlaying: Boolean,
    audioOnlyAvailable: Boolean,
) {
    val host = activity ?: return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    PictureInPictureApi26.updatePlaybackAction(host, isPlaying, audioOnlyAvailable)
}

fun supportsPictureInPicture(activity: Activity?): Boolean {
    return activity != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
}

private fun isInPictureInPictureMode(activity: Activity?): Boolean {
    return activity != null && activity.isInPictureInPictureMode
}
