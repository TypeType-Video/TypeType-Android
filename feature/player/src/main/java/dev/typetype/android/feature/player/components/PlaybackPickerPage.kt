package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.feature.player.state.ResizeMode
import dev.typetype.android.playback.DecoderSupport

@Composable
internal fun PlaybackPickerPage(
    title: String,
    options: List<PlaybackPickerOption>,
    selectedKey: String?,
    emptyLabel: String,
    onBack: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { PlaybackOptionsPageHeader(title = title, onBack = onBack) }
        if (options.isEmpty()) {
            item { PlaybackOptionsHint(text = emptyLabel) }
        }
        items(options, key = { it.key ?: "off" }) { option ->
            val decoderLabel = when (option.decoderSupport) {
                DecoderSupport.Hardware ->
                    stringResource(R.string.playback_options_hardware_decoder)
                DecoderSupport.Software ->
                    stringResource(R.string.playback_options_software_decoder)
                else -> null
            }
            PlaybackOptionsRadioRow(
                label = option.label,
                supportingLabel = listOfNotNull(option.supportingLabel, decoderLabel)
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(" · "),
                selected = option.key == selectedKey,
                onSelect = { onSelect(option.key) },
            )
        }
    }
}

@Composable
internal fun ResizeMode.label(): String = when (this) {
    ResizeMode.Fit -> stringResource(R.string.player_resize_fit)
    ResizeMode.Crop -> stringResource(R.string.player_resize_crop)
    ResizeMode.Stretch -> stringResource(R.string.player_resize_stretch)
}

@Composable
internal fun resizeModeOptions(): List<PlaybackPickerOption> =
    listOf(ResizeMode.Fit, ResizeMode.Stretch, ResizeMode.Crop)
        .map { PlaybackPickerOption(it.name, it.label()) }
