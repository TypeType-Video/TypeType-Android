package dev.typetype.android.feature.shorts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The thumbs thrown by double taps on a Short. Each one lives for the time of its flight. */
@Stable
internal class ShortsLikeBursts {
    val flying = mutableStateListOf<Burst>()
    private var next = 0

    fun throwAt(point: Offset) {
        flying += Burst(id = next++, at = point, tilt = TILTS[next % TILTS.size])
    }

    data class Burst(val id: Int, val at: Offset, val tilt: Float)
}

/** A thumb born under the finger: it springs up, leans, then rises and fades. */
@Composable
internal fun ShortsLikeBurstLayer(bursts: ShortsLikeBursts, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        bursts.flying.forEach { burst ->
            key(burst.id) {
                val grow = remember { Animatable(0f) }
                val flight = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    launch { grow.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
                    flight.animateTo(1f, tween(FLIGHT_MILLIS, delayMillis = HOLD_MILLIS, easing = EaseOut))
                    bursts.flying.remove(burst)
                }
                Icon(
                    imageVector = Icons.Filled.ThumbUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .offset { IntOffset((burst.at.x - SIZE.toPx() / 2).roundToInt(), (burst.at.y - SIZE.toPx()).roundToInt()) }
                        .size(SIZE)
                        .graphicsLayer {
                            scaleX = grow.value
                            scaleY = grow.value
                            rotationZ = burst.tilt
                            translationY = -RISE.toPx() * flight.value
                            alpha = 1f - flight.value
                        },
                )
            }
        }
    }
}

private val SIZE = 96.dp
private val RISE = 72.dp
private val TILTS = floatArrayOf(-14f, 9f, -5f, 16f)
private const val HOLD_MILLIS = 220
private const val FLIGHT_MILLIS = 480
