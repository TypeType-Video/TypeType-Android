package dev.typetype.android.feature.library

import dev.typetype.android.core.ui.components.EmptyState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R

@Composable
fun emptyMessageFor(filter: String, default: String): String =
    if (filter.isBlank()) default else stringResource(R.string.library_filter_no_match, filter)

@Composable
fun EmptyTab(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    EmptyState(title = message, actionLabel = actionLabel, onAction = onAction)
}
