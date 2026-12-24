package dev.typetype.android.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.areStatusBarsVisible
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space
import kotlinx.coroutines.launch

/**
 * The form a sheet takes on a phone held sideways: a panel on the end side, so what is behind stays in view beside it.
 * A bottom sheet there covered the whole video. It leaves by a touch outside, the back gesture or a push to the edge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppSidePanel(
    onDismissRequest: () -> Unit,
    dismissible: Boolean,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    val barsHidden = !WindowInsets.areStatusBarsVisible
    val travel = Motion.natural<Float>()
    val scope = rememberCoroutineScope()
    val hidden = remember { Animatable(1f) }
    val leave: () -> Unit = {
        if (dismissible) {
            scope.launch {
                hidden.animateTo(1f, travel)
                onDismissRequest()
            }
        }
    }
    Dialog(
        onDismissRequest = leave,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setDimAmount(0f)
            // A new window brings the system bars back over a fullscreen video; it keeps them as it found them.
            if (barsHidden) {
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        LaunchedEffect(Unit) { hidden.animateTo(0f, travel) }
        val towardsEdge = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
        BoxWithConstraints(Modifier.fillMaxSize().pointerInput(dismissible) { detectTapGestures { leave() } }) {
            val width = minOf(MAX_WIDTH, maxWidth * WIDTH_FRACTION)
            val widthPx = constraints.maxWidth * (width / maxWidth)
            val leaveVelocityPx = with(LocalDensity.current) { LEAVE_VELOCITY.toPx() }
            Surface(
                color = containerColor,
                shape = RoundedCornerShape(topStart = Radius.sheet, bottomStart = Radius.sheet),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(width)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = size.width * hidden.value * towardsEdge }
                    .pointerInput(Unit) { detectTapGestures { } }
                    .draggable(
                        state = rememberDraggableState { delta ->
                            val next = (hidden.value + delta * towardsEdge / widthPx).coerceIn(0f, 1f)
                            scope.launch { hidden.snapTo(next) }
                        },
                        orientation = Orientation.Horizontal,
                        enabled = dismissible,
                        onDragStopped = { velocity ->
                            if (hidden.value > LEAVE_FRACTION || velocity * towardsEdge > leaveVelocityPx) {
                                leave()
                            } else {
                                hidden.animateTo(0f, travel)
                            }
                        },
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical),
                        )
                        .padding(top = Space.md),
                    content = content,
                )
            }
        }
    }
}

private val MAX_WIDTH = 420.dp
private val LEAVE_VELOCITY = 600.dp
private const val WIDTH_FRACTION = 0.46f
private const val LEAVE_FRACTION = 0.35f
