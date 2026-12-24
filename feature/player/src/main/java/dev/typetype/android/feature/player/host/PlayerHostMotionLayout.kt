package dev.typetype.android.feature.player.host

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.rememberCoroutineScope
import dev.typetype.android.core.ui.theme.Motion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.player.components.LocalPlayerSurfaceSnapping
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerHostMotionLayout(
    target: PlayerHostTarget,
    requestStamp: Long,
    miniAnchorPx: Float,
    containerHeightPx: Float,
    miniHeightPx: Float,
    dragEnabled: Boolean,
    miniContentEnabled: Boolean,
    onTargetSettled: (PlayerHostTarget) -> Unit,
    onProgressChange: (Float) -> Unit,
    onDragAnchorCrossed: () -> Unit = {},
    onDragSettled: () -> Unit = {},
    modifier: Modifier = Modifier,
    backEnabled: Boolean = false,
    onBack: () -> Unit = {},
    corner: MiniCorner? = null,
    miniContent: @Composable () -> Unit,
    expandedContent: @Composable (() -> Float) -> Unit,
) {
    val anchors = remember(miniAnchorPx) {
        DraggableAnchors {
            PlayerHostTarget.Expanded at 0f
            PlayerHostTarget.Mini at miniAnchorPx
        }
    }
    val anchoredState = remember {
        AnchoredDraggableState(initialValue = target.draggableTarget())
    }
    val transitionProgress = remember { mutableFloatStateOf(0f) }
    val miniContentVisible by remember {
        derivedStateOf { transitionProgress.floatValue > 0.001f }
    }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val edgeColor = MaterialTheme.colorScheme.outlineVariant
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    var dragSettlementPending by remember { mutableStateOf(false) }
    val viewportSnapping by remember {
        derivedStateOf {
            isDragged || transitionProgress.floatValue > 0.001f
        }
    }
    val settle = Motion.natural<Float>()
    val scope = rememberCoroutineScope()
    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(anchoredState, animationSpec = settle)
    val nestedScrollConnection = remember(anchoredState, dragEnabled, flingBehavior) {
        playerHostNestedScrollConnection(anchoredState, flingBehavior, dragEnabled)
    }
    LaunchedEffect(anchors, requestStamp) {
        val requestedTarget = target.draggableTarget()
        anchoredState.updateAnchors(anchors, requestedTarget)
        if (anchoredState.currentValue != requestedTarget || anchoredState.offset != anchors.positionOf(requestedTarget)) {
            anchoredState.animateTo(requestedTarget, settle)
        }
    }
    LaunchedEffect(anchoredState) {
        snapshotFlow { anchoredState.settledValue }
            .distinctUntilChanged()
            .collect(onTargetSettled)
    }
    LaunchedEffect(anchoredState, isDragged) {
        if (!isDragged) return@LaunchedEffect
        snapshotFlow { anchoredState.targetValue }
            .distinctUntilChanged()
            .drop(1)
            .collect { onDragAnchorCrossed() }
    }
    LaunchedEffect(anchoredState) {
        snapshotFlow {
            isDragged to (
                !anchoredState.isAnimationRunning &&
                    anchoredState.currentValue == anchoredState.settledValue &&
                    anchoredState.targetValue == anchoredState.settledValue
                )
        }.distinctUntilChanged().collect { (dragged, settled) ->
            if (dragged) {
                dragSettlementPending = true
            } else if (dragSettlementPending && settled) {
                dragSettlementPending = false
                onDragSettled()
            }
        }
    }

    LaunchedEffect(anchoredState, miniAnchorPx, containerHeightPx, miniHeightPx) {
        snapshotFlow {
            playerHostTransition(
                offsetPx = anchoredState.offset,
                miniAnchorPx = miniAnchorPx,
                containerHeightPx = containerHeightPx,
                miniHeightPx = miniHeightPx,
                isAnimationRunning = anchoredState.isAnimationRunning,
            ).progress
        }.collect { progress ->
            transitionProgress.floatValue = progress
            onProgressChange(progress)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .playerHostGeometry(
                state = anchoredState,
                miniAnchorPx = miniAnchorPx,
                containerHeightPx = containerHeightPx,
                miniHeightPx = miniHeightPx,
                corner = corner,
            )
            .then(if (corner == null) Modifier else Modifier.roundedTowardsCorner(corner) { transitionProgress.floatValue })
            .testTag(PLAYER_HOST_OVERLAY_TAG)
            .nestedScroll(nestedScrollConnection)
            .anchoredDraggable(
                state = anchoredState,
                orientation = Orientation.Vertical,
                enabled = dragEnabled,
                interactionSource = interactionSource,
                flingBehavior = flingBehavior,
            )
            .drawBehind {
                drawRect(
                    lerp(
                        start = Color.Black,
                        stop = if (corner == null) surfaceColor else cardColor,
                        fraction = transitionProgress.floatValue,
                    ),
                )
                if (corner != null) drawCardEdge(corner, edgeColor, transitionProgress.floatValue)
            }
    ) {
        CompositionLocalProvider(LocalPlayerSurfaceSnapping provides viewportSnapping) {
            // The page is the same child either way: turning a tablet must not rebuild the player.
            Box(if (corner == null) Modifier.matchParentSize() else Modifier.keepPageWidth(corner), propagateMinConstraints = true) {
                expandedContent { transitionProgress.floatValue }
            }
            if (miniContentEnabled && miniContentVisible) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val progress = transitionProgress.floatValue
                        alpha = ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    },
                ) {
                    miniContent()
                }
            }
        }
    }
    // Declared after the page so it is asked before the page's own back handlers, like the handler it replaces.
    PredictiveBackHandler(enabled = backEnabled) { swipe ->
        try {
            swipe.collect { event ->
                val peek = miniAnchorPx * BACK_PEEK * FastOutSlowInEasing.transform(event.progress)
                anchoredState.anchoredDrag { dragTo(peek) }
            }
            onBack()
        } catch (cancelled: CancellationException) {
            scope.launch { anchoredState.animateTo(PlayerHostTarget.Expanded, settle) }
            throw cancelled
        }
    }
}

private const val BACK_PEEK = 0.3f

private fun Modifier.playerHostGeometry(
    state: AnchoredDraggableState<PlayerHostTarget>,
    miniAnchorPx: Float,
    containerHeightPx: Float,
    miniHeightPx: Float,
    corner: MiniCorner?,
): Modifier = layout { measurable, constraints ->
    val transition = playerHostTransition(
        offsetPx = state.offset,
        miniAnchorPx = miniAnchorPx,
        containerHeightPx = containerHeightPx,
        miniHeightPx = miniHeightPx,
        isAnimationRunning = state.isAnimationRunning,
    )
    val fullWidth = constraints.maxWidth
    val width = corner?.widthAt(transition.progress, fullWidth) ?: fullWidth
    val placeable = measurable.measure(Constraints.fixed(width, transition.heightPx))
    layout(fullWidth, placeable.height) {
        val x = corner?.startAt(transition.progress, fullWidth) ?: 0
        placeable.placeRelative(IntOffset(x, transition.offsetPx))
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun playerHostNestedScrollConnection(
    state: AnchoredDraggableState<PlayerHostTarget>,
    flingBehavior: TargetedFlingBehavior,
    enabled: Boolean,
): NestedScrollConnection = object : NestedScrollConnection {
    private val scrollScope = object : ScrollScope {
        override fun scrollBy(pixels: Float): Float = state.dispatchRawDelta(pixels)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val offset = state.offset.takeIf(Float::isFinite) ?: 0f
        if (!enabled || offset <= 0f || available.y == 0f) return Offset.Zero
        return Offset(0f, state.dispatchRawDelta(available.y))
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (!enabled || available.y <= 0f) return Offset.Zero
        return Offset(0f, state.dispatchRawDelta(available.y))
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val offset = state.offset.takeIf(Float::isFinite) ?: 0f
        if (!enabled || offset <= 0f) return Velocity.Zero
        val remaining = with(flingBehavior) { scrollScope.performFling(available.y) }
        state.animateTo(requireNotNull(state.anchors.closestAnchor(state.requireOffset())))
        return Velocity(0f, available.y - remaining)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val offset = state.offset.takeIf(Float::isFinite) ?: 0f
        if (!enabled || offset <= 0f) return Velocity.Zero
        val velocity = available.y.takeIf { it != 0f } ?: consumed.y
        with(flingBehavior) { scrollScope.performFling(velocity) }
        state.animateTo(requireNotNull(state.anchors.closestAnchor(state.requireOffset())))
        return Velocity(0f, available.y)
    }
}

private fun PlayerHostTarget.draggableTarget(): PlayerHostTarget = when (this) {
    PlayerHostTarget.Embedded, PlayerHostTarget.Hidden -> PlayerHostTarget.Expanded
    else -> this
}
