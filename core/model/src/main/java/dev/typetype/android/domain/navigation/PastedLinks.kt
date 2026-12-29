package dev.typetype.android.domain.navigation

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// The page a link leads to on the supported sites, or on a TypeType instance.
object PastedLinks {
    // Anyone can paste a link of any instance, but a link tapped in a text may be of a site that only looks like one.
    fun resolve(text: String, isInstance: (host: String) -> Boolean = { true }): LinkTarget? {
        val url = linkIn(text.trim())?.toHttpUrlOrNull() ?: return null
        val target = target(url, isInstance)
        return if (target is LinkTarget.Video) target.copy(startMillis = linkStartMillis(url.toString()) ?: target.startMillis) else target
    }

    // YouTube wraps links in redirects that report the click and hide where they lead.
    fun withoutRedirect(text: String): String {
        val link = linkIn(text.trim()) ?: return text
        return link.toHttpUrlOrNull()?.let(YoutubeLinks::redirected)?.toHttpUrlOrNull()?.toString() ?: link
    }

    // The share buttons of phone apps copy the title along with the link, so one link among words still counts.
    private fun linkIn(text: String): String? = videoIdUrl(text)
        ?: text.takeIf(WITHOUT_SCHEME::matches)?.let { "https://$it" }
        ?: LINK.findAll(text).singleOrNull()?.value

    fun videoIdUrl(id: String): String? = when {
        NICONICO_ID.matches(id) -> "https://www.nicovideo.jp/watch/${id.lowercase()}"
        NICONICO_LIVE_ID.matches(id) -> "https://live.nicovideo.jp/watch/${id.lowercase()}"
        BILIBILI_ID.matches(id) -> "https://www.bilibili.com/video/$id"
        else -> null
    }

    private fun target(url: HttpUrl, isInstance: (String) -> Boolean): LinkTarget? {
        val follow = { link: String -> resolve(link, isInstance) }
        val path = url.pathSegments.filter { it.isNotEmpty() }
        return when {
            url.host == "youtu.be" -> youtubeVideo(path.firstOrNull())
            url.on("youtube.com") || url.on("youtube-nocookie.com") -> YoutubeLinks.target(url, path, follow)
            url.on("nicovideo.jp") || url.host == "nico.ms" -> NiconicoLinks.target(url, path)
            url.on("bilibili.com") || url.host == "b23.tv" -> BilibiliLinks.target(url, path)
            url.on("twitch.tv") -> TwitchLinks.target(url, path)
            isInstance(url.host) -> TypeTypeLinks.target(url, path, follow)
            else -> null
        }
    }

    private val NICONICO_ID = Regex("(?:sm|nm|so)\\d{1,12}", RegexOption.IGNORE_CASE)
    private val NICONICO_LIVE_ID = Regex("lv\\d{1,12}", RegexOption.IGNORE_CASE)
    private val BILIBILI_ID = Regex("(?:BV1[A-Za-z0-9]{9}|[aA][vV]\\d{2,16})")
    private val WITHOUT_SCHEME = Regex("(?:[a-z0-9-]+\\.)+[a-z]{2,}(?::\\d{1,5})?/\\S+", RegexOption.IGNORE_CASE)
    private val LINK = Regex("https?://[^\\s<>\"“”「」【】]+", RegexOption.IGNORE_CASE)
}

internal fun HttpUrl.on(domain: String): Boolean = host == domain || host.endsWith(".$domain")

internal fun youtubeVideo(id: String?): LinkTarget? =
    id?.takeIf(YOUTUBE_ID::matches)?.let { LinkTarget.Video("https://www.youtube.com/watch?v=$it") }

private val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")
