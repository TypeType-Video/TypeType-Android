package dev.typetype.android.domain.navigation

import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls
import okhttp3.HttpUrl

internal object TwitchLinks {
    fun target(url: HttpUrl, path: List<String>): LinkTarget? {
        val first = path.firstOrNull()
        return when (url.host) {
            "player.twitch.tv" -> video(url.queryParameter("video")) ?: login(url.queryParameter("channel"))
            "clips.twitch.tv" -> clip(if (first == "embed") url.queryParameter("clip") else first.takeIf { path.size == 1 })
            else -> when (first) {
                "search" -> searchTerm(url.queryParameter("term"))?.let(LinkTarget::TwitchSearch)
                "directory" -> directory(path)
                "popout", "embed" -> login(path.getOrNull(1))
                "moderator" -> login(path.getOrNull(1))
                else -> page(url, path)
            }
        }
    }

    private fun page(url: HttpUrl, path: List<String>): LinkTarget? {
        val second = path.getOrNull(1)
        return when (val parsed = TwitchUrls.parse(url.toString())) {
            is TwitchTarget.Live -> login(parsed.login)
            is TwitchTarget.Vod -> video(parsed.id)
            is TwitchTarget.Clip -> clip(parsed.slug)
            null -> when (second) {
                in VIDEO_PATHS -> video(path.getOrNull(2))
                in CHANNEL_TABS -> login(path.first())
                else -> null
            }
        }
    }

    // Twitch names a game by its slug today and by its plain name in older links.
    private fun directory(path: List<String>): LinkTarget? {
        val name = path.getOrNull(2)
        return when (path.getOrNull(1)) {
            "category" -> name?.takeIf(SLUG::matches)?.let(LinkTarget::TwitchCategory)
            "game" -> searchTerm(name)?.let(LinkTarget::TwitchSearch)
            "all" -> path.getOrNull(3)?.takeIf { name == "tags" && TAG.matches(it) }?.let(LinkTarget::TwitchSearch)
            else -> null
        }
    }

    private fun login(name: String?): LinkTarget? =
        (TwitchUrls.parse("https://www.twitch.tv/$name").takeIf { name != null } as? TwitchTarget.Live)
            ?.let { LinkTarget.Channel(TwitchUrls.live(it.login)) }

    private fun video(id: String?): LinkTarget? =
        id?.removePrefix("v")?.takeIf(NUMBER::matches)?.let { LinkTarget.Video(TwitchUrls.vod(it)) }

    private fun clip(slug: String?): LinkTarget? =
        slug?.takeIf(CLIP::matches)?.let { LinkTarget.Video(TwitchUrls.clip(it)) }

    private val VIDEO_PATHS = setOf("v", "video")
    private val CHANNEL_TABS = setOf("videos", "clips", "about", "schedule", "home", "chat")
    private val NUMBER = Regex("\\d{1,20}")
    private val CLIP = Regex("[A-Za-z0-9_-]{4,100}")
    private val SLUG = Regex("[a-z0-9-]{1,100}")
    private val TAG = Regex("[\\p{L}\\p{Nd}]{1,25}")
}
