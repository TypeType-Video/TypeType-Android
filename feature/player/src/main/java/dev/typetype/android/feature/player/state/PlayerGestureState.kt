package dev.typetype.android.feature.player.state

import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf

enum class GestureSide { Left, Right }
enum class DragMode { None, Brightness, Volume, Seek, FullscreenEnter, FullscreenExit }
enum class ResizeMode { Fit, Crop, Stretch }

fun ResizeMode.next(): ResizeMode = when (this) {
    ResizeMode.Fit -> ResizeMode.Stretch
    ResizeMode.Stretch -> ResizeMode.Crop
    ResizeMode.Crop -> ResizeMode.Fit
}

@Stable
class PlayerGestureState {
    val seekHintSide: MutableState<GestureSide> = mutableStateOf(GestureSide.Right)
    val seekHintVisible: MutableState<Boolean> = mutableStateOf(false)
    val seekHintSeconds = mutableIntStateOf(0)
    val seekHintPulse: MutableLongState = mutableLongStateOf(0L)
    val playbackHintPlaying: MutableState<Boolean?> = mutableStateOf(null)
    val playbackHintPulse: MutableLongState = mutableLongStateOf(0L)
    val brightnessOverlayActive: MutableState<Boolean> = mutableStateOf(false)
    val brightnessFraction = mutableFloatStateOf(0.5f)
    val volumeOverlayActive: MutableState<Boolean> = mutableStateOf(false)
    val volumeFraction = mutableFloatStateOf(0.5f)
    val volumeBoost = mutableFloatStateOf(1f)
    val resizeMode: MutableState<ResizeMode> = mutableStateOf(ResizeMode.Fit)
    val dragMode: MutableState<DragMode> = mutableStateOf(DragMode.None)
    val seekDragStartMs: MutableLongState = mutableLongStateOf(0L)
    val seekDragTargetMs: MutableLongState = mutableLongStateOf(0L)
    val seekDragOverlayActive: MutableState<Boolean> = mutableStateOf(false)
    val fineSeeking: MutableState<Boolean> = mutableStateOf(false)
    val longPressBoostActive: MutableState<Boolean> = mutableStateOf(false)

    fun showSeekHint(side: GestureSide, seconds: Int) {
        val continuing = seekHintVisible.value && seekHintSide.value == side
        seekHintSeconds.intValue = if (continuing) seekHintSeconds.intValue + seconds else seconds
        seekHintSide.value = side
        seekHintVisible.value = true
        seekHintPulse.longValue += 1L
    }

    fun hideSeekHint() {
        seekHintVisible.value = false
    }

    fun showPlaybackHint(isPlaying: Boolean) {
        playbackHintPlaying.value = isPlaying
        playbackHintPulse.longValue += 1L
    }
}
