package dev.typetype.android.feature.player.host

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import coil3.compose.AsyncImage
import dev.typetype.android.core.ui.player.VideoOpenOrigin
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import kotlin.math.roundToInt

/** The first moments of a video: the touched image flies to the player while the page rises under it. */
@Stable
internal class PlayerOpening {
    var departure by mutableStateOf<VideoOpenOrigin.Departure?>(null)
        private set
    private var openedUrl by mutableStateOf<String?>(null)
    private var entered by mutableStateOf(false)
    private val travel = Animatable(1f)
    private val flight = Animatable(0f)

    val flying by derivedStateOf { flight.value > 0f }

    /** The page waits for the end of the travel before it draws its own poster or builds the loaded player. */
    val travelling by derivedStateOf { travel.value < TRAVEL_DONE }
    val flightAlpha: Float get() = flight.value

    fun progress(url: String?): Float = if (url != openedUrl) 0f else travel.value.coerceIn(0f, 1f)

    /** True while the player comes in from nothing; decided in the frame the video changes, before any effect runs. */
    fun entering(url: String?): Boolean = if (url != openedUrl) openedUrl == null else entered && travel.value < 1f

    /** How much of the app the entering player already hides: the app bars fade at the same pace. */
    fun cover(url: String?): Float =
        if (entering(url)) (progress(url) / ENTRANCE_FADE).coerceIn(0f, 1f) else 1f

    suspend fun open(
        url: String,
        departure: VideoOpenOrigin.Departure?,
        spatial: AnimationSpec<Float>,
        fade: AnimationSpec<Float>,
    ) {
        val fromNothing = openedUrl == null
        this.departure = departure
        if (departure == null && !fromNothing) return settle(url)
        entered = fromNothing
        travel.snapTo(0f)
        flight.snapTo(if (departure == null) 0f else 1f)
        openedUrl = url
        travel.animateTo(1f, spatial)
        flight.animateTo(0f, fade)
    }

    suspend fun settle(url: String?) {
        travel.snapTo(1f)
        flight.snapTo(0f)
        openedUrl = url
        if (url == null) departure = null
    }
}

internal val LocalPlayerOpening = compositionLocalOf<PlayerOpening?> { null }

internal fun Modifier.playerEntrance(opening: PlayerOpening, url: String?, viewport: Rect, fallbackRisePx: Float) =
    graphicsLayer {
        if (!opening.entering(url)) return@graphicsLayer
        val progress = opening.progress(url)
        val rise = opening.departure?.let { (it.bounds.top - viewport.top).coerceAtLeast(0f) } ?: fallbackRisePx
        alpha = opening.cover(url)
        translationY = rise * (1f - progress)
    }

internal fun Modifier.dimmedBehindEntrance(opening: PlayerOpening, url: String?) = drawBehind {
    if (opening.entering(url)) {
        drawRect(Color.Black, alpha = HOUSE_LIGHTS_DIM * opening.cover(url))
    }
}

@Composable
internal fun PlayerOpeningFlight(opening: PlayerOpening, url: String?, viewport: Rect, hostOrigin: () -> Offset) {
    val departure = opening.departure ?: return
    if (!opening.flying) return
    val from = remember(departure) { departure.bounds.translate(-hostOrigin().x, -hostOrigin().y) }
    AsyncImage(
        model = buildImageUrl(LocalServerBaseUrl.current, departure.imageUrl.orEmpty()),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .layout { measurable, constraints ->
                val rect = lerp(from, viewport, opening.progress(url))
                val placeable = measurable.measure(
                    Constraints.fixed(rect.width.roundToInt().coerceAtLeast(1), rect.height.roundToInt().coerceAtLeast(1)),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(rect.left.roundToInt(), rect.top.roundToInt())
                }
            }
            .graphicsLayer {
                alpha = opening.flightAlpha
                shape = RoundedCornerShape(departure.cornerPx * (1f - opening.progress(url)))
                clip = true
            }
            .drawWithContent {
                drawContent()
                drawRect(Color.Black, alpha = POSTER_DIM * opening.progress(url))
            },
    )
}

internal const val POSTER_DIM = 0.28f
private const val ENTRANCE_FADE = 0.25f
private const val TRAVEL_DONE = 0.92f
private const val HOUSE_LIGHTS_DIM = 0.5f
