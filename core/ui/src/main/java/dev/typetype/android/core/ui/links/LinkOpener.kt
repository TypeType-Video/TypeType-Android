package dev.typetype.android.core.ui.links

import androidx.compose.runtime.staticCompositionLocalOf
import dev.typetype.android.domain.navigation.LinkTarget

/** Opens a link in TypeType when it has a page for it, or asks before leaving the app. */
interface LinkOpener {
    /** Whether the link opens in TypeType: what covers the page can then go away. */
    fun open(link: String): Boolean

    fun open(target: LinkTarget)
}

val LocalLinkOpener = staticCompositionLocalOf<LinkOpener> {
    object : LinkOpener {
        override fun open(link: String): Boolean = false

        override fun open(target: LinkTarget) = Unit
    }
}
