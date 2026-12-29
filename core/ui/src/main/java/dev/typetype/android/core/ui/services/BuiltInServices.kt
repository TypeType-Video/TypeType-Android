package dev.typetype.android.core.ui.services

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import dev.typetype.android.R

/** A service the server knows without a plugin. */
data class BuiltInService(
    val id: Int,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val brandColor: Color,
)

val BuiltInServices = listOf(
    BuiltInService(0, R.string.settings_default_service_youtube, R.drawable.ic_service_youtube, Color(0xFFFF0000)),
    BuiltInService(6, R.string.settings_default_service_niconico, R.drawable.ic_service_niconico, Color(0xFF231815)),
    BuiltInService(5, R.string.settings_default_service_bilibili, R.drawable.ic_service_bilibili, Color(0xFF00A1D6)),
)
