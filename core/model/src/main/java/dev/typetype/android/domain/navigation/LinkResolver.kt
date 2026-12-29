package dev.typetype.android.domain.navigation

import dev.typetype.android.domain.search.SearchRepository
import javax.inject.Inject

class LinkResolver @Inject constructor(private val searchRepository: SearchRepository) {
    suspend fun resolve(text: String, isInstance: (host: String) -> Boolean = { true }): LinkTarget? {
        val target = PastedLinks.resolve(text, isInstance)
        if (target !is LinkTarget.ShortLink) return target
        val page = searchRepository.followShortLink(target.code).getOrNull() ?: return null
        return PastedLinks.resolve(page)?.takeIf { it !is LinkTarget.ShortLink }
    }
}
