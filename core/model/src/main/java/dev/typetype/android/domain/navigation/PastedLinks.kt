package dev.typetype.android.domain.navigation

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls

sealed interface LinkTarget {
    data class Video(val url: String) : LinkTarget

    data class Channel(val url: String) : LinkTarget

    data class Playlist(val url: String) : LinkTarget

    // A b23.tv share link: only the server follows it to the real page.
    data class ShortLink(val code: String) : LinkTarget
}

// The page a pasted link leads to: the supported sites, and links copied from any TypeType instance.
object PastedLinks {
    fun resolve(text: String): LinkTarget? = linkIn(text.trim())?.toHttpUrlOrNull()?.let { target(it) }

    // The share buttons of phone apps copy the title along with the link, so one link among words still counts.
    private fun linkIn(text: String): String? = videoIdUrl(text)
        ?: text.takeIf(WITHOUT_SCHEME::matches)?.let { "https://$it" }
        ?: LINK.findAll(text).singleOrNull()?.value

    internal fun videoIdUrl(id: String): String? = when {
        NICONICO_ID.matches(id) -> "https://www.nicovideo.jp/watch/${id.lowercase()}"
        NICONICO_LIVE_ID.matches(id) -> "https://live.nicovideo.jp/watch/${id.lowercase()}"
        BILIBILI_ID.matches(id) -> "https://www.bilibili.com/video/$id"
        else -> null
    }

    private fun target(url: HttpUrl): LinkTarget? {
        val path = url.pathSegments.filter { it.isNotEmpty() }
        return when {
            url.host == "youtu.be" -> youtubeVideo(path.firstOrNull())
            url.on("youtube.com") || url.on("youtube-nocookie.com") -> YoutubeLinks.target(url, path, ::resolve)
            url.on("nicovideo.jp") || url.host == "nico.ms" -> NiconicoLinks.target(url, path)
            url.on("bilibili.com") || url.host == "b23.tv" -> BilibiliLinks.target(url, path)
            url.on("twitch.tv") -> twitch(url, path)
            else -> TypeTypeLinks.target(url, path, ::resolve)
        }
    }

    private fun twitch(url: HttpUrl, path: List<String>): LinkTarget? {
        val parsed = TwitchUrls.parse(url.toString())
        val video = url.queryParameter("video")?.removePrefix("v") ?: path.getOrNull(2)?.takeIf { path[1] in CHANNEL_VIDEO }
        val clip = url.queryParameter("clip")
        val channel = url.queryParameter("channel")
        return when {
            url.host == "player.twitch.tv" && channel != null -> LinkTarget.Channel(TwitchUrls.live(channel))
            url.host == "clips.twitch.tv" && clip != null -> LinkTarget.Video(TwitchUrls.clip(clip))
            video != null && video.all(Char::isDigit) -> LinkTarget.Video(TwitchUrls.vod(video))
            parsed is TwitchTarget.Live -> LinkTarget.Channel(TwitchUrls.live(parsed.login))
            parsed is TwitchTarget.Vod -> LinkTarget.Video(TwitchUrls.vod(parsed.id))
            parsed is TwitchTarget.Clip -> LinkTarget.Video(TwitchUrls.clip(parsed.slug))
            else -> null
        }
    }

    private val CHANNEL_VIDEO = setOf("v", "video")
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
