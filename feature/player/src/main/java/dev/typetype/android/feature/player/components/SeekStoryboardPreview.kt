package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.domain.stream.StreamStoryboardFrame

internal const val PLAYER_SEEK_STORYBOARD_PREVIEW_TAG = "player_seek_storyboard_preview"

private val PREVIEW_WIDTH = 160.dp
private val PREVIEW_HEIGHT = 90.dp

// No veil is drawn while a finger slides over the picture: the shadow keeps the words legible on a bright scene.
private val READABLE_ON_PICTURE = Shadow(color = Color.Black.copy(alpha = 0.8f), blurRadius = 10f)

@Composable
internal fun SeekStoryboardPreview(
    frame: StreamStoryboardFrame?,
    timecode: String,
    modifier: Modifier = Modifier,
    scene: String? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(PREVIEW_WIDTH)
            .testTag(PLAYER_SEEK_STORYBOARD_PREVIEW_TAG),
    ) {
        frame?.let { StoryboardFrame(frame = it) }
        if (!scene.isNullOrBlank()) {
            Text(
                text = scene,
                style = MaterialTheme.typography.labelMedium.copy(shadow = READABLE_ON_PICTURE),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Space.xs),
            )
        }
        Text(
            text = timecode,
            style = MaterialTheme.typography.titleSmall.copy(shadow = READABLE_ON_PICTURE),
            color = Color.White,
            modifier = Modifier.padding(top = Space.xs),
        )
    }
}

@Composable
private fun StoryboardFrame(frame: StreamStoryboardFrame) {
    val scale = PREVIEW_WIDTH.value / frame.width
    Box(
        modifier = Modifier
            .size(PREVIEW_WIDTH, PREVIEW_HEIGHT)
            .clip(RoundedCornerShape(Radius.image))
            .background(Color.Black),
    ) {
        // The whole sheet is laid at the scale of one frame, then slid so the wanted frame fills the window.
        // Width decides the scale and the top stays put: the last sheet of a video can be shorter than the others.
        AsyncImage(
            model = frame.url,
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopStart,
            modifier = Modifier
                .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                .offset(x = (-frame.x * scale).dp, y = (-frame.y * scale).dp)
                .requiredWidth((frame.sheetWidth * scale).dp),
        )
    }
}
