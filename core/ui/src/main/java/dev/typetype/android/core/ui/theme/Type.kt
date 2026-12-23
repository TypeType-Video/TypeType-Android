package dev.typetype.android.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.typetype.android.domain.preferences.AppearanceFont
import dev.typetype.android.R

private val TitleFamily = FontFamily(Font(R.font.anybody_title, FontWeight.Bold))

private fun style(size: Int, line: Int, weight: FontWeight, family: FontFamily = FontFamily.Default) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp,
)

// The whole app reads in five sizes: page 30, section 20, body 16, label 14, note 12.
internal fun typographyFor(font: AppearanceFont, manga: Boolean): Typography {
    val titleFamily = when {
        manga -> FontFamily.Monospace
        font == AppearanceFont.TypeType -> TitleFamily
        font == AppearanceFont.Expressive -> FontFamily.Serif
        else -> FontFamily.Default
    }
    val titleWeight = when {
        manga -> FontWeight.Black
        font == AppearanceFont.TypeType -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }
    val page = style(30, 34, titleWeight, titleFamily)
    val section = style(20, 26, titleWeight, titleFamily)
    val body = style(16, 22, FontWeight.Normal)
    val label = style(14, 20, FontWeight.Normal)
    val note = style(12, 16, FontWeight.Normal)
    return Typography(
        displayLarge = page,
        displayMedium = page,
        displaySmall = page,
        headlineLarge = page,
        headlineMedium = page,
        headlineSmall = section,
        titleLarge = section,
        titleMedium = body.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = label.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = body,
        bodyMedium = label,
        bodySmall = note,
        labelLarge = label.copy(fontWeight = FontWeight.Medium),
        labelMedium = note.copy(fontWeight = FontWeight.Medium),
        labelSmall = note.copy(fontWeight = FontWeight.Medium),
    )
}

// The wide letter is the app speaking. A creator's title on its own page keeps the reading letter, at section size.
val Typography.contentTitle: TextStyle
    get() = titleMedium.copy(fontSize = titleLarge.fontSize, lineHeight = titleLarge.lineHeight)
