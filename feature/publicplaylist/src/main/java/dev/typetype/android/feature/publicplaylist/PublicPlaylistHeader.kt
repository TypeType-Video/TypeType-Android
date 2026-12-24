package dev.typetype.android.feature.publicplaylist

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AlbumHeader
import dev.typetype.android.core.ui.components.albumFacts
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.knownCountOrNull
import dev.typetype.android.domain.search.SearchPlaylist
import java.text.NumberFormat

@Composable
fun PublicPlaylistHeader(
    playlist: SearchPlaylist,
    loadedCount: Int,
    loadedSeconds: Long,
    hasMore: Boolean,
    canSave: Boolean,
    isSaved: Boolean,
    saveInFlight: Boolean,
    saveErrorMessage: String?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleSaved: () -> Unit,
) {
    // The total length is only true once every page is here; until then the playlist says how many videos it has.
    val known = playlist.streamCount.knownCountOrNull()?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()
    val facts = when {
        !hasMore -> albumFacts(loadedCount, loadedSeconds)
        known != null -> albumFacts(known, null)
        else -> stringResource(R.string.public_playlist_loaded_count, NumberFormat.getIntegerInstance().format(loadedCount))
    }
    val bookmark: @Composable () -> Unit = {
        if (canSave) {
            IconButton(onClick = onToggleSaved, enabled = !saveInFlight) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isSaved) R.string.public_playlist_saved else R.string.public_playlist_save,
                    ),
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
    AlbumHeader(
        title = playlist.title,
        byline = playlist.uploaderName,
        facts = facts,
        coverUrl = playlist.thumbnailUrl,
        onPlay = onPlay,
        onShuffle = onShuffle,
        playEnabled = loadedCount > 0,
        extra = bookmark,
        // With nothing to play, only the bookmark is left.
        actions = bookmark.takeIf { loadedCount == 0 && !hasMore },
    ) {
        val note = saveErrorMessage ?: stringResource(R.string.public_playlist_sign_in_to_save).takeIf { !canSave }
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = if (saveErrorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.xl).padding(top = Space.md),
            )
        }
    }
}
