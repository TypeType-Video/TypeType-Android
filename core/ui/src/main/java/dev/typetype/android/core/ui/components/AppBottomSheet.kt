package dev.typetype.android.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import dev.typetype.android.core.ui.util.windowHeightDp

/**
 * A bottom sheet that stops under the status bar. ModalBottomSheet pads its content by the part of that bar it
 * covers: a sheet nearly as tall as the screen shrank while it was dragged down, and each new height sent it back up.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(),
    sheetGesturesEnabled: Boolean = true,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val phoneHeldSideways = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        windowHeightDp() < SIDE_PANEL_BELOW_HEIGHT_DP
    if (phoneHeldSideways) {
        AppSidePanel(onDismissRequest, dismissible = sheetGesturesEnabled, containerColor = containerColor) {
            CompositionLocalProvider(LocalSheetOnTheSide provides true) { content() }
        }
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.statusBarsPadding(),
        sheetState = sheetState,
        sheetGesturesEnabled = sheetGesturesEnabled,
        containerColor = containerColor,
        dragHandle = dragHandle,
        contentWindowInsets = { BottomSheetDefaults.windowInsets.only(WindowInsetsSides.Bottom) },
        properties = properties,
        content = content,
    )
}

/** The height a long list or a chat takes in a sheet: most of the screen from the bottom, all of a side panel. */
@Composable
@ReadOnlyComposable
fun tallSheetFraction(): Float = if (LocalSheetOnTheSide.current) 1f else TALL_SHEET_FRACTION

private val LocalSheetOnTheSide = compositionLocalOf { false }
private const val SIDE_PANEL_BELOW_HEIGHT_DP = 480
private const val TALL_SHEET_FRACTION = 0.7f
