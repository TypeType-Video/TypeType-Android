package dev.typetype.android.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import dev.typetype.android.domain.preferences.AccentColor
import dev.typetype.android.domain.preferences.AppearanceMode
import dev.typetype.android.domain.preferences.AppearancePersonality
import dev.typetype.android.domain.preferences.AppearanceTheme
import dev.typetype.android.domain.preferences.AppPreferences
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback

@Composable
fun TypeTypeTheme(
    preferences: AppPreferences = AppPreferences(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveAmoled = preferences.appearanceAmoled &&
        preferences.appearanceMode != AppearanceMode.Light
    val dark = when (preferences.appearanceMode) {
        AppearanceMode.Light -> false
        AppearanceMode.Dark -> true
        AppearanceMode.System -> effectiveAmoled || systemDark
    }
    val (accent, accentSoft) = accentColors(preferences.accentColor)
    val context = LocalContext.current
    val dynamic = preferences.appearancePersonality == AppearancePersonality.Classic &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (preferences.appearanceTheme == AppearanceTheme.Dynamic ||
            (preferences.appearanceTheme == AppearanceTheme.TypeType &&
                preferences.accentColor == AccentColor.System))
    val dynamicScheme = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        else -> null
    }
    val colorScheme = when {
        preferences.appearancePersonality == AppearancePersonality.Manga ->
            mangaScheme(
                preferences.mangaPaper,
                preferences.appearanceTheme,
                accent,
                accentSoft,
                amoled = effectiveAmoled,
                isDark = dark,
            )
        dynamicScheme != null && effectiveAmoled -> dynamicScheme.withAmoledSurfaces()
        dynamicScheme != null -> dynamicScheme
        dark -> themedDarkScheme(
            preferences.appearanceTheme,
            accent,
            accentSoft,
            effectiveAmoled,
        )
        else -> themedLightScheme(preferences.appearanceTheme, accent, accentSoft)
    }
    val appearance = preferences.toAppearance()
    CompositionLocalProvider(
        LocalTypeTypeAppearance provides appearance,
        LocalAnimatedStatePlayback provides (appearance.transitionMillis > 0),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = motionSchemeFor(appearance.motion),
            shapes = shapesFor(appearance),
            typography = typographyFor(preferences.appearanceFont, appearance.isManga),
            content = content,
        )
    }
}

private fun AppPreferences.toAppearance() = TypeTypeAppearance(
    personality = appearancePersonality,
    motion = appearanceMotion,
    headlineMarker = mangaHeadlineMarker,
    screentone = mangaScreentone,
    speedLines = mangaSpeedLines,
    starburst = mangaStarburst,
    inkedIcons = mangaInkedIcons,
    panelTilt = mangaPanelTilt,
    thumbnailSize = thumbnailSize,
)
