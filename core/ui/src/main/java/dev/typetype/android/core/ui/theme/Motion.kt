package dev.typetype.android.core.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import dev.typetype.android.domain.preferences.AppearanceMotion

// Three motions for everything that moves; fades use the matching effects spec.
object Motion {
    @Composable
    @ReadOnlyComposable
    fun <T> quick(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> natural(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> ample(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> fade(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()
}

internal fun motionSchemeFor(motion: AppearanceMotion): MotionScheme = when (motion) {
    AppearanceMotion.Full -> MotionScheme.expressive()
    AppearanceMotion.Subtle -> MotionScheme.standard()
    AppearanceMotion.Off -> StillMotionScheme
}

private object StillMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}
