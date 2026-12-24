package dev.typetype.android.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import dev.typetype.android.domain.preferences.AccentColor
import dev.typetype.android.domain.preferences.AppearanceTheme
import dev.typetype.android.domain.preferences.MangaPaper

internal fun accentColors(accentColor: AccentColor): Pair<Color, Color> = when (accentColor) {
    AccentColor.Red -> AccentRed to Red300
    AccentColor.Blue -> AccentBlue to Blue300
    AccentColor.Yellow -> AccentYellow to Color(0xFFFDE68A)
    AccentColor.Green -> AccentGreen to Color(0xFF86EFAC)
    AccentColor.Purple -> AccentPurple to Color(0xFFE9D5FF)
    AccentColor.Violet -> AccentViolet to Color(0xFFC4B5FD)
    AccentColor.Monochrome -> AccentMonochrome to Zinc300
    AccentColor.System -> AccentBlue to Blue300
}

internal fun classicDarkScheme(accent: Color, accentSoft: Color, amoled: Boolean): ColorScheme {
    val background = if (amoled) Color.Black else Zinc950
    val surface = if (amoled) Color.Black else Zinc900
    return darkColorScheme(
        primary = accent,
        onPrimary = Zinc950,
        primaryContainer = accent,
        onPrimaryContainer = Zinc950,
        secondary = accent,
        onSecondary = Zinc950,
        secondaryContainer = Zinc800,
        onSecondaryContainer = Zinc100,
        tertiary = accentSoft,
        onTertiary = Zinc950,
        tertiaryContainer = Zinc800,
        onTertiaryContainer = Zinc100,
        inverseSurface = Zinc100,
        inverseOnSurface = Zinc900,
        inversePrimary = accent,
        background = background,
        onBackground = Zinc100,
        surface = surface,
        onSurface = Zinc100,
        surfaceVariant = Zinc800,
        onSurfaceVariant = Zinc400,
        outline = Zinc700,
        outlineVariant = Zinc800,
        error = Red400,
        onError = White,
    ).withDepths(ground = background, surface = surface, raised = Zinc800)
}

internal fun classicLightScheme(accent: Color, accentSoft: Color): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = Zinc950,
    primaryContainer = accentSoft,
    onPrimaryContainer = Zinc950,
    secondary = accent,
    onSecondary = Zinc950,
    // Every tone Material would otherwise fill with its own violet is named here.
    secondaryContainer = Color(0xFFE4E4E7),
    onSecondaryContainer = Zinc950,
    tertiary = accent,
    onTertiary = Zinc950,
    tertiaryContainer = Color(0xFFE4E4E7),
    onTertiaryContainer = Zinc950,
    inverseSurface = Zinc900,
    inverseOnSurface = Zinc100,
    inversePrimary = accentSoft,
    background = Color(0xFFF7F7F8),
    onBackground = Zinc950,
    surface = White,
    onSurface = Zinc950,
    surfaceVariant = Color(0xFFE4E4E7),
    onSurfaceVariant = Zinc700,
    outline = Zinc500,
    outlineVariant = Zinc300,
    error = Red600,
    onError = White,
).withDepths(ground = Color(0xFFF7F7F8), surface = White, raised = Color(0xFFE4E4E7))

// Three depths only: every Material container level lands on the ground, a surface or a raised surface.
internal fun ColorScheme.withDepths(ground: Color, surface: Color, raised: Color): ColorScheme = copy(
    background = ground,
    surface = surface,
    surfaceDim = ground,
    surfaceBright = raised,
    surfaceContainerLowest = ground,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = raised,
    surfaceContainerHighest = raised,
)

internal fun themedDarkScheme(
    theme: AppearanceTheme,
    accent: Color,
    accentSoft: Color,
    amoled: Boolean,
): ColorScheme {
    val base = classicDarkScheme(accent, accentSoft, amoled)
    if (theme == AppearanceTheme.TypeType || theme == AppearanceTheme.Dynamic || amoled) return base
    val colors = themeSurfaceColors(theme)
    return base.copy(
        background = colors.darkBackground,
        surface = colors.darkSurface,
        surfaceVariant = colors.darkVariant,
        outline = colors.darkOutline,
        outlineVariant = colors.darkVariant,
    ).withDepths(colors.darkBackground, colors.darkSurface, colors.darkVariant)
}

internal fun ColorScheme.withAmoledSurfaces(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color.Black,
    surfaceContainerHighest = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color.Black,
)

internal fun themedLightScheme(
    theme: AppearanceTheme,
    accent: Color,
    accentSoft: Color,
): ColorScheme {
    val base = classicLightScheme(accent, accentSoft)
    if (theme == AppearanceTheme.TypeType || theme == AppearanceTheme.Dynamic) return base
    val colors = themeSurfaceColors(theme)
    return base.copy(
        background = colors.lightBackground,
        surface = colors.lightSurface,
        surfaceVariant = colors.lightVariant,
        outline = colors.lightOutline,
        outlineVariant = colors.lightOutline,
    ).withDepths(colors.lightBackground, colors.lightSurface, colors.lightVariant)
}

private data class ThemeSurfaceColors(
    val lightBackground: Color,
    val lightSurface: Color,
    val lightVariant: Color,
    val lightOutline: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkVariant: Color,
    val darkOutline: Color,
)

private fun themeSurfaceColors(theme: AppearanceTheme): ThemeSurfaceColors = when (theme) {
    AppearanceTheme.Nord -> ThemeSurfaceColors(
        lightBackground = Color(0xFFECEFF4),
        lightSurface = Color(0xFFFFFFFF),
        lightVariant = Color(0xFFD8DEE9),
        lightOutline = Color(0xFF8A96A8),
        darkBackground = Color(0xFF2E3440),
        darkSurface = Color(0xFF3B4252),
        darkVariant = Color(0xFF434C5E),
        darkOutline = Color(0xFF616E82),
    )
    AppearanceTheme.Cream -> ThemeSurfaceColors(
        lightBackground = Color(0xFFFFF7ED),
        lightSurface = Color(0xFFFFFBEB),
        lightVariant = Color(0xFFFED7AA),
        lightOutline = Color(0xFFB45309),
        darkBackground = Color(0xFF261A12),
        darkSurface = Color(0xFF3B2418),
        darkVariant = Color(0xFF51301D),
        darkOutline = Color(0xFF9A6A4A),
    )
    AppearanceTheme.Forest -> ThemeSurfaceColors(
        lightBackground = Color(0xFFF0FDF4),
        lightSurface = Color(0xFFFFFFFF),
        lightVariant = Color(0xFFDCFCE7),
        lightOutline = Color(0xFF4D7C5B),
        darkBackground = Color(0xFF0B1F14),
        darkSurface = Color(0xFF102A1B),
        darkVariant = Color(0xFF173A25),
        darkOutline = Color(0xFF5D9270),
    )
    AppearanceTheme.Plum -> ThemeSurfaceColors(
        lightBackground = Color(0xFFFAF5FF),
        lightSurface = Color(0xFFFFFFFF),
        lightVariant = Color(0xFFF3E8FF),
        lightOutline = Color(0xFF8B5BA8),
        darkBackground = Color(0xFF1D1028),
        darkSurface = Color(0xFF2A1738),
        darkVariant = Color(0xFF3B2050),
        darkOutline = Color(0xFF9567AD),
    )
    AppearanceTheme.TypeType, AppearanceTheme.Dynamic -> error("Theme has no static surfaces")
}

internal fun mangaScheme(
    paper: MangaPaper,
    theme: AppearanceTheme,
    accent: Color,
    accentSoft: Color,
    amoled: Boolean,
    isDark: Boolean,
): ColorScheme {
    val usesPaperSurfaces = theme == AppearanceTheme.TypeType || theme == AppearanceTheme.Dynamic
    val darkMode = isDark || amoled
    val darkSurface = if (usesPaperSurfaces) darkMode || paper != MangaPaper.Day else darkMode
    val background = if (amoled) {
        Color.Black
    } else {
        when (paper) {
            MangaPaper.Day -> if (darkMode) Color(0xFF211F1A) else Color(0xFFFFFDF5)
            MangaPaper.Night -> Color.Black
            MangaPaper.Nord -> Color(0xFF2E3440)
        }
    }
    val surface = if (amoled) {
        Color.Black
    } else {
        when (paper) {
            MangaPaper.Day -> if (darkMode) Color(0xFF302B23) else Color(0xFFFFFAE8)
            MangaPaper.Night -> Color(0xFF121212)
            MangaPaper.Nord -> Color(0xFF3B4252)
        }
    }
    val ink = if (darkSurface) Color(0xFFF5F3EA) else Color(0xFF171717)
    val base = if (darkSurface) {
        themedDarkScheme(theme, accent, accentSoft, amoled = false)
    } else {
        themedLightScheme(theme, accent, accentSoft)
    }
    val activeBackground = if (amoled) Color.Black
    else if (usesPaperSurfaces) background else base.background
    val activeSurface = if (amoled) Color.Black
    else if (usesPaperSurfaces) surface else base.surface
    val activeVariant = if (usesPaperSurfaces) surface else base.surfaceVariant
    return base.copy(
        primary = accent,
        onPrimary = Color(0xFF111111),
        primaryContainer = accentSoft,
        onPrimaryContainer = Color(0xFF111111),
        secondary = accent,
        onSecondary = Color(0xFF111111),
        tertiary = accent,
        background = activeBackground,
        onBackground = ink,
        surface = activeSurface,
        onSurface = ink,
        surfaceVariant = activeVariant,
        onSurfaceVariant = ink.copy(alpha = 0.72f),
        surfaceContainerHigh = activeVariant,
        surfaceContainerHighest = activeVariant,
        surfaceContainerLow = activeSurface,
        surfaceContainer = activeSurface,
        surfaceContainerLowest = activeBackground,
        surfaceDim = activeBackground,
        surfaceBright = activeSurface,
        outline = ink,
        outlineVariant = ink.copy(alpha = 0.42f),
        error = if (darkSurface) Red300 else Red600,
        onError = if (darkSurface) Color.Black else White,
    )
}
