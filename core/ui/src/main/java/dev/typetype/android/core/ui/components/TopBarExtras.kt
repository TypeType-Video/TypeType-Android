package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** What the page on screen adds to the bar of the app: a choice beside its name, a button of its own. */
@Stable
class TopBarExtras {
    var beside: (@Composable () -> Unit)? by mutableStateOf(null)
        private set
    var actions: (@Composable RowScope.() -> Unit)? by mutableStateOf(null)
        private set

    private var owner: Any? = null

    fun show(owner: Any, beside: @Composable () -> Unit, actions: @Composable RowScope.() -> Unit) {
        this.owner = owner
        this.beside = beside
        this.actions = actions
    }

    // The page that arrives lends its extras before the page that leaves lets go: only the last lender may clear.
    fun clear(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        beside = null
        actions = null
    }
}

val LocalTopBarExtras = staticCompositionLocalOf<TopBarExtras?> { null }

/** Lends [beside] and [actions] to the bar of the app for as long as the caller is on screen. */
@Composable
fun TopBarExtras(
    beside: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val extras = LocalTopBarExtras.current ?: return
    val currentBeside by rememberUpdatedState(beside)
    val currentActions by rememberUpdatedState(actions)
    DisposableEffect(extras) {
        val owner = Any()
        extras.show(owner, beside = { currentBeside() }, actions = { currentActions() })
        onDispose { extras.clear(owner) }
    }
}
