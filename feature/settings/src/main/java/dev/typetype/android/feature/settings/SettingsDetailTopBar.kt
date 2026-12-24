package dev.typetype.android.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.typetype.android.core.ui.components.PageTopBar

@Composable
fun SettingsDetailTopBar(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PageTopBar(title = title, onNavigateBack = onNavigateBack, modifier = modifier)
}
