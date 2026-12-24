package dev.typetype.android.core.ui.components

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.util.Formats

@Composable
fun VideoDurationBadge(durationSeconds: Long, modifier: Modifier = Modifier) {
    if (durationSeconds <= 0L) return
    Text(
        text = Formats.duration(durationSeconds),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(horizontal = Space.sm, vertical = 2.dp),
    )
}
