package dev.typetype.android.feature.player

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import dev.typetype.android.core.ui.util.WindowHelper

// The orientation is asked for at once; the system bars follow `immersive`, which a caller can hold back until the
// screen has turned so the page does not jump under a status bar that leaves early.
@Composable
fun PlayerFullscreenEffect(
    activity: Activity?,
    isFullscreen: Boolean,
    locksLandscape: Boolean,
    restoresPortraitOnExit: Boolean = false,
    immersive: Boolean = isFullscreen,
    uprightFullscreen: Boolean = false,
) {
    LaunchedEffect(isFullscreen, locksLandscape, restoresPortraitOnExit, uprightFullscreen) {
        activity ?: return@LaunchedEffect
        activity.requestedOrientation = when {
            isFullscreen && locksLandscape && uprightFullscreen -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            isFullscreen && locksLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            !isFullscreen && restoresPortraitOnExit -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    LaunchedEffect(immersive) {
        val window = activity?.window ?: return@LaunchedEffect
        WindowHelper.toggleFullscreen(window, isFullscreen = immersive)
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            WindowHelper.toggleFullscreen(window, isFullscreen = false)
        }
    }
}
