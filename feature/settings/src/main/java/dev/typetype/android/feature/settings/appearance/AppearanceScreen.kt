package dev.typetype.android.feature.settings.appearance

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.KomiStoreAttribution
import dev.typetype.android.core.ui.components.SettingsSectionHeader
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.windowHeightDp
import dev.typetype.android.domain.preferences.AppPreferences
import dev.typetype.android.domain.preferences.AppearanceMode
import dev.typetype.android.domain.preferences.AppearancePersonality
import dev.typetype.android.domain.preferences.AppearanceTheme
import dev.typetype.android.feature.settings.SettingsDetailTopBar

@Composable
fun AppearanceRoute(
    onNavigateBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppearanceScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun AppearanceScreen(
    state: AppPreferences,
    onAction: (AppearanceAction) -> Unit,
    onNavigateBack: () -> Unit,
) {
    // The preview stays in sight while a choice is made; a window too low for that lets it scroll with the rest.
    val pinned = windowHeightDp() >= PINNED_PREVIEW_MIN_HEIGHT_DP
    val preview = @Composable { AppearancePreview(state, Modifier.padding(horizontal = Space.edge, vertical = Space.sm)) }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsDetailTopBar(
                title = stringResource(R.string.settings_appearance_title),
                onNavigateBack = onNavigateBack,
            )
            if (pinned) preview()
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                if (!pinned) item(key = "preview") { preview() }
                appearanceSection(R.string.appearance_style)
                appearancePersonalityItems(state, onAction)
                appearanceSection(R.string.appearance_theme)
                appearanceThemeItems(state, onAction)
                if (state.appearancePersonality == AppearancePersonality.Manga) {
                    appearanceSection(R.string.appearance_manga_paper)
                    mangaPaperItems(state, onAction)
                    appearanceSection(R.string.appearance_manga_details)
                    mangaDetailItems(state, onAction)
                }
                appearanceSection(R.string.appearance_mode)
                appearanceModeItems(state, onAction)
                if (state.appearanceMode != AppearanceMode.Light) appearanceAmoledItem(state, onAction)
                appearanceSection(R.string.settings_appearance_accent_color)
                item {
                    val accentDisabled = state.appearanceTheme == AppearanceTheme.Dynamic &&
                        state.appearancePersonality == AppearancePersonality.Classic &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    AccentChooser(
                        current = state.accentColor,
                        accentDisabled = accentDisabled,
                        onAction = onAction,
                    )
                }
                appearanceSection(R.string.appearance_typography)
                appearanceFontItems(state, onAction)
                appearanceSection(R.string.appearance_motion)
                appearanceMotionItems(state, onAction)
                appearanceSection(R.string.appearance_thumbnails)
                appearanceThumbnailItems(state, onAction)
                appearanceSection(R.string.tab_library)
                appearanceLibraryItems(state, onAction)
                item { KomiStoreAttribution() }
            }
        }
    }
}

private const val PINNED_PREVIEW_MIN_HEIGHT_DP = 520

private fun androidx.compose.foundation.lazy.LazyListScope.appearanceSection(title: Int) {
    item(key = "section-$title", contentType = "section") {
        Box(Modifier.padding(horizontal = Space.lg)) { SettingsSectionHeader(stringResource(title)) }
    }
}
