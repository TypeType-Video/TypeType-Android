package dev.typetype.android.feature.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.TypeTypeSwitch
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.preferences.AccentColor
import dev.typetype.android.domain.preferences.AppPreferences
import dev.typetype.android.domain.preferences.AppearanceFont
import dev.typetype.android.domain.preferences.AppearanceMode
import dev.typetype.android.domain.preferences.AppearanceMotion
import dev.typetype.android.domain.preferences.AppearancePersonality
import dev.typetype.android.domain.preferences.AppearanceTheme
import dev.typetype.android.domain.preferences.LibraryPresentation
import dev.typetype.android.domain.preferences.MangaHeadlineMarker
import dev.typetype.android.domain.preferences.MangaPaper
import dev.typetype.android.domain.preferences.ThumbnailSize

private data class LabelledOption<T>(val value: T, val title: Int, val subtitle: Int? = null)
private data class AccentSwatch(val accent: AccentColor, val label: Int, val color: Color)

private val personalityOptions = listOf(
    LabelledOption(AppearancePersonality.Classic, R.string.appearance_classic, R.string.appearance_classic_description),
    LabelledOption(AppearancePersonality.Manga, R.string.appearance_manga, R.string.appearance_manga_description),
)
private val libraryOptions = listOf(
    LabelledOption(LibraryPresentation.Pages, R.string.appearance_library_pages, R.string.appearance_library_pages_description),
    LabelledOption(LibraryPresentation.Shelves, R.string.appearance_library_shelves, R.string.appearance_library_shelves_description),
)
private val modeOptions = listOf(
    LabelledOption(AppearanceMode.System, R.string.appearance_system),
    LabelledOption(AppearanceMode.Light, R.string.appearance_light),
    LabelledOption(AppearanceMode.Dark, R.string.appearance_dark),
)
private val themeOptions = listOf(
    LabelledOption(AppearanceTheme.TypeType, R.string.appearance_theme_typetype, R.string.appearance_theme_typetype_description),
    LabelledOption(AppearanceTheme.Dynamic, R.string.appearance_theme_dynamic, R.string.appearance_theme_dynamic_description),
    LabelledOption(AppearanceTheme.Nord, R.string.appearance_theme_nord),
    LabelledOption(AppearanceTheme.Cream, R.string.appearance_theme_cream),
    LabelledOption(AppearanceTheme.Forest, R.string.appearance_theme_forest),
    LabelledOption(AppearanceTheme.Plum, R.string.appearance_theme_plum),
)
private val paperOptions = listOf(
    LabelledOption(MangaPaper.Day, R.string.appearance_paper_day),
    LabelledOption(MangaPaper.Night, R.string.appearance_paper_night),
    LabelledOption(MangaPaper.Nord, R.string.appearance_paper_nord),
)
private val fontOptions = listOf(
    LabelledOption(AppearanceFont.TypeType, R.string.appearance_font_typetype, R.string.appearance_font_typetype_description),
    LabelledOption(AppearanceFont.System, R.string.appearance_font_system, R.string.appearance_font_system_description),
    LabelledOption(AppearanceFont.Expressive, R.string.appearance_font_expressive, R.string.appearance_font_expressive_description),
)
private val motionOptions = listOf(
    LabelledOption(AppearanceMotion.Full, R.string.appearance_motion_full),
    LabelledOption(AppearanceMotion.Subtle, R.string.appearance_motion_subtle),
    LabelledOption(AppearanceMotion.Off, R.string.appearance_motion_off),
)
private val thumbnailOptions = listOf(
    LabelledOption(ThumbnailSize.Small, R.string.appearance_thumbnails_small, R.string.appearance_thumbnails_small_description),
    LabelledOption(ThumbnailSize.Standard, R.string.appearance_thumbnails_standard, R.string.appearance_thumbnails_standard_description),
    LabelledOption(ThumbnailSize.Large, R.string.appearance_thumbnails_large, R.string.appearance_thumbnails_large_description),
)
private val accents = listOf(
    AccentSwatch(AccentColor.System, R.string.accent_system, Color(0xFF8AB4F8)),
    AccentSwatch(AccentColor.Red, R.string.accent_red, Color(0xFFEF4444)),
    AccentSwatch(AccentColor.Blue, R.string.accent_blue, Color(0xFF60A5FA)),
    AccentSwatch(AccentColor.Yellow, R.string.accent_yellow, Color(0xFFFBBF24)),
    AccentSwatch(AccentColor.Green, R.string.accent_green, Color(0xFF34D399)),
    AccentSwatch(AccentColor.Purple, R.string.accent_purple, Color(0xFFC084FC)),
    AccentSwatch(AccentColor.Violet, R.string.accent_violet, Color(0xFFA78BFA)),
    AccentSwatch(AccentColor.Monochrome, R.string.accent_monochrome, Color(0xFFE4E4E7)),
)

fun androidx.compose.foundation.lazy.LazyListScope.appearancePersonalityItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(personalityOptions, state.appearancePersonality) {
    onAction(AppearanceAction.SelectPersonality(it))
}

fun androidx.compose.foundation.lazy.LazyListScope.appearanceLibraryItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(libraryOptions, state.libraryPresentation) { onAction(AppearanceAction.SelectLibraryPresentation(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.appearanceThumbnailItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(thumbnailOptions, state.thumbnailSize) { onAction(AppearanceAction.SelectThumbnailSize(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.appearanceModeItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(modeOptions, state.appearanceMode) { onAction(AppearanceAction.SelectMode(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.appearanceThemeItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(themeOptions, state.appearanceTheme) { onAction(AppearanceAction.SelectTheme(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.mangaPaperItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(paperOptions, state.mangaPaper) { onAction(AppearanceAction.SelectMangaPaper(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.appearanceFontItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(fontOptions, state.appearanceFont) { onAction(AppearanceAction.SelectFont(it)) }

fun androidx.compose.foundation.lazy.LazyListScope.appearanceMotionItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = options(motionOptions, state.appearanceMotion) { onAction(AppearanceAction.SelectMotion(it)) }

private fun <T> androidx.compose.foundation.lazy.LazyListScope.options(
    entries: List<LabelledOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    items(entries.size, contentType = { "appearance-option" }) { index ->
        val option = entries[index]
        AppearanceOptionRow(option, option.value == selected) { onSelect(option.value) }
    }
}

@Composable
private fun <T> AppearanceOptionRow(option: LabelledOption<T>, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onClick,
        ).padding(horizontal = Space.edge, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(stringResource(option.title), style = MaterialTheme.typography.bodyLarge)
            option.subtitle?.let {
                Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.appearanceAmoledItem(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) = item {
    AppearanceToggleRow(
        title = R.string.appearance_amoled,
        subtitle = R.string.appearance_amoled_description,
        checked = state.appearanceAmoled,
        onCheckedChange = { onAction(AppearanceAction.SetAmoled(it)) },
    )
}

fun androidx.compose.foundation.lazy.LazyListScope.mangaDetailItems(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
) {
    val markers = listOf(
        LabelledOption(MangaHeadlineMarker.None, R.string.appearance_marker_none),
        LabelledOption(MangaHeadlineMarker.Stamp, R.string.appearance_marker_stamp),
        LabelledOption(MangaHeadlineMarker.SpeedLines, R.string.appearance_marker_speed_lines),
    )
    options(markers, state.mangaHeadlineMarker) { onAction(AppearanceAction.SelectHeadlineMarker(it)) }
    mangaToggle(R.string.appearance_screentone, MangaDecoration.Screentone, state.mangaScreentone, onAction)
    mangaToggle(R.string.appearance_speed_lines, MangaDecoration.SpeedLines, state.mangaSpeedLines, onAction)
    mangaToggle(R.string.appearance_starburst, MangaDecoration.Starburst, state.mangaStarburst, onAction)
    mangaToggle(R.string.appearance_inked_icons, MangaDecoration.InkedIcons, state.mangaInkedIcons, onAction)
    mangaToggle(R.string.appearance_panel_tilt, MangaDecoration.PanelTilt, state.mangaPanelTilt, onAction)
}

private fun androidx.compose.foundation.lazy.LazyListScope.mangaToggle(
    title: Int,
    decoration: MangaDecoration,
    checked: Boolean,
    onAction: (AppearanceAction) -> Unit,
) = item {
    AppearanceToggleRow(title, null, checked) {
        onAction(AppearanceAction.SetMangaDecoration(decoration, it))
    }
}

@Composable
private fun AppearanceToggleRow(
    title: Int,
    subtitle: Int?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = Space.edge, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TypeTypeSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AccentChooser(
    current: AccentColor,
    accentDisabled: Boolean = false,
    onAction: (AppearanceAction) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.edge, vertical = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        accents.forEach { swatch ->
            val label = stringResource(swatch.label)
            Column(
                modifier = Modifier
                    .alpha(if (accentDisabled) 0.38f else 1f)
                    .selectable(
                        selected = swatch.accent == current,
                        enabled = !accentDisabled,
                        role = Role.RadioButton,
                    ) { onAction(AppearanceAction.SelectAccent(swatch.accent)) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(48.dp).background(swatch.color, CircleShape)
                        .border(if (swatch.accent == current) 3.dp else 1.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
                )
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
