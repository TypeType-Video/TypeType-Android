package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import kotlin.math.roundToInt

private val BoostColor = Color(0xFFFF9F1C)

@Composable
internal fun PlayerLevelOverlay(
    visible: Boolean,
    fraction: Float,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    boostMax: Float = 1f,
) {
    val boosted = fraction > 1f && boostMax > 1f
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(Motion.fade()) + scaleIn(initialScale = 0.86f),
        exit = fadeOut(Motion.fade()) + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .background(Color.Black.copy(alpha = 0.62f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(Space.md)) {
                drawArc(
                    color = Color.White.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                )
                val clampedFraction = fraction.coerceIn(0f, 1f)
                if (clampedFraction > 0f) {
                    drawArc(
                        color = if (boosted) BoostColor.copy(alpha = 0.45f) else Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * clampedFraction,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                if (boosted) {
                    drawArc(
                        color = BoostColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ((fraction - 1f) / (boostMax - 1f)).coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (boosted) BoostColor else Color.White,
                    modifier = Modifier.size(if (boostMax > 1f) 52.dp else 64.dp),
                )
                if (boostMax > 1f) {
                    Text(
                        text = stringResource(R.string.player_gesture_volume_percent, (fraction * 100).roundToInt()),
                        color = if (boosted) BoostColor else Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
