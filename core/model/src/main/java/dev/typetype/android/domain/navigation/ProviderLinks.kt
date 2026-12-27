package dev.typetype.android.domain.navigation

import okhttp3.HttpUrl

internal object YoutubeLinks {
    fun target(url: HttpUrl, path: List<String>, follow: (String) -> LinkTarget?): LinkTarget? {
        val first = path.firstOrNull()
        val second = path.getOrNull(1)
        val list = url.queryParameter("list")?.takeIf(LIST_ID::matches)
        redirected(url)?.let { return follow(it) }
        return when {
            first in VIDEO_PATHS && second != "videoseries" && second != null -> youtubeVideo(second)
            (first == null || first == "watch") && url.queryParameter("v") != null -> youtubeVideo(url.queryParameter("v"))
            first in LIST_PATHS && list != null -> LinkTarget.Playlist("https://www.youtube.com/playlist?list=$list")
            first == "results" -> searchFor(url.queryParameter("search_query"), YOUTUBE_SERVICE)
            first == "search" && url.host == "music.youtube.com" -> searchFor(url.queryParameter("q"), YOUTUBE_SERVICE)
            first == "hashtag" -> searchTerm(second)?.let { searchFor("#$it", YOUTUBE_SERVICE) }
            else -> channel(url, first, second)?.copy(section = SECTIONS[path.last()])
        }
    }

    fun redirected(url: HttpUrl): String? = when {
        !url.on("youtube.com") -> null
        url.encodedPath == "/redirect" -> url.queryParameter("q")
        url.encodedPath == "/attribution_link" ->
            url.queryParameter("u")?.takeIf { it.startsWith("/") && !it.startsWith("//") }?.let { "https://www.youtube.com$it" }
        else -> null
    }

    private fun channel(url: HttpUrl, first: String?, second: String?): LinkTarget.Channel? {
        val name = when {
            first == null -> null
            first == "channel" -> second?.takeIf(CHANNEL_ID::matches)?.let { "channel/$it" }
            first == "c" || first == "user" -> second?.takeIf(NAME::matches)?.let { "$first/$it" }
            HANDLE.matches(first) -> first
            url.host == "music.youtube.com" || first.lowercase() in PAGES -> null
            else -> first.takeIf(NAME::matches)
        }
        return name?.let { LinkTarget.Channel("https://www.youtube.com/$it") }
    }

    val CHANNEL_ID = Regex("UC[A-Za-z0-9_-]{22}")
    val HANDLE = Regex("@[\\p{L}\\p{N}._-]{2,48}")
    val LIST_ID = Regex("[A-Za-z0-9_-]{10,64}")
    private val NAME = Regex("[\\p{L}\\p{N}._-]{1,100}")
    private val VIDEO_PATHS = setOf("embed", "live", "shorts", "v", "e", "watch")
    private val LIST_PATHS = setOf("playlist", "watch", "embed")
    private val SECTIONS = mapOf(
        "streams" to ChannelSection.Live,
        "playlists" to ChannelSection.Playlists,
        "community" to ChannelSection.Posts,
        "posts" to ChannelSection.Posts,
    )
    private val PAGES = (
        "about account ads attribution_link channel channels clip copyright courses creators embed feed gaming hashtag " +
            "howyoutubeworks jobs kids learning live logout movies music new news oembed pair playables playlist podcasts " +
            "post premium reporthistory results robots.txt shopping shorts signin signup source sports store " +
            "supported_browsers t testtube trending tv upload verify_age watch yt youtubei"
        ).split(' ').toSet()
}

internal object NiconicoLinks {
    fun target(url: HttpUrl, path: List<String>): LinkTarget? {
        val owned = path.size == 4 && path[0] == "user"
        val (kind, id) = if (owned) path[2] to path[3] else path.firstOrNull() to path.getOrNull(1)
        val short = url.host == "nico.ms" && path.size == 1
        val number = id?.takeIf(NUMBER::matches)
        return when {
            url.host in SITE && kind in SEARCHES -> searchFor(id, NICONICO_SERVICE)
            short && CHANNEL_ID.matches(kind.orEmpty()) -> channel("channel/$kind")
            short || kind == "watch" -> PastedLinks.videoIdUrl((if (short) kind else id).orEmpty())?.let(LinkTarget::Video)
            url.host == "ch.nicovideo.jp" -> when {
                kind == "channel" && CHANNEL_ID.matches(id.orEmpty()) -> channel("channel/$id")
                (path.size == 1 || path.size == 2 && id in CHANNEL_TABS) && kind !in PAGES && SLUG.matches(kind.orEmpty()) -> channel(kind.orEmpty())
                else -> null
            }
            number == null -> null
            kind == "mylist" || kind == "series" -> LinkTarget.Playlist("https://www.nicovideo.jp/$kind/$number")
            kind == "user" -> LinkTarget.Channel("https://www.nicovideo.jp/user/$number")
            else -> null
        }
    }

    private fun channel(path: String) = LinkTarget.Channel("https://ch.nicovideo.jp/$path")

    private val NUMBER = Regex("\\d{1,12}")
    private val CHANNEL_ID = Regex("ch\\d{1,12}")
    private val SLUG = Regex("[A-Za-z0-9_-]{1,64}")
    private val PAGES = setOf("channel", "my", "portal", "search", "static")
    private val CHANNEL_TABS = setOf("video", "live", "lives")
    private val SEARCHES = setOf("search", "tag")
    private val SITE = setOf("nicovideo.jp", "www.nicovideo.jp", "sp.nicovideo.jp")
}

internal object BilibiliLinks {
    fun target(url: HttpUrl, path: List<String>): LinkTarget? {
        val first = path.firstOrNull()
        video(url, path)?.let { return it }
        return when (url.host) {
            "b23.tv" -> first?.takeIf { path.size == 1 && CODE.matches(it) }?.let(LinkTarget::ShortLink)
            "live.bilibili.com" -> number(first)?.let { LinkTarget.Video("https://live.bilibili.com/$it") }
            "space.bilibili.com" -> number(first)?.let { mid -> list(url, path, mid) ?: channel(mid) }
            "search.bilibili.com" -> searchFor(url.queryParameter("keyword"), BILIBILI_SERVICE)
            else -> when (first) {
                "search" -> searchFor(url.queryParameter("keyword"), BILIBILI_SERVICE)
                "space" -> number(path.getOrNull(1))?.let(::channel)
                "medialist" -> playlist(path.getOrNull(2).orEmpty(), url.queryParameter("business"), url.queryParameter("business_id"))
                else -> null
            }
        }
    }

    private fun video(url: HttpUrl, path: List<String>): LinkTarget? {
        val id = url.queryParameter("bvid")
            ?: url.queryParameter("aid")?.let { "av$it" }
            ?: path.getOrNull(path.indexOf("video") + 1)
        val part = (url.queryParameter("p") ?: url.queryParameter("page"))?.toIntOrNull()?.takeIf { it > 1 }
        return id?.takeIf(VIDEO_ID::matches)
            ?.let { LinkTarget.Video("https://www.bilibili.com/video/$it" + part?.let { p -> "?p=$p" }.orEmpty()) }
    }

    private fun list(url: HttpUrl, path: List<String>, mid: String): LinkTarget? = when (path.getOrNull(1)) {
        "lists" -> playlist(mid, LIST_TYPES[url.queryParameter("type")], path.getOrNull(2))
        "channel" -> playlist(mid, LIST_PAGES[path.getOrNull(2)], url.queryParameter("sid"))
        else -> null
    }

    private fun playlist(mid: String, business: String?, id: String?): LinkTarget? = number(id)
        ?.takeIf { business in LIST_TYPES.values }
        ?.let { LinkTarget.Playlist("https://www.bilibili.com/medialist/play/$mid?business=$business&business_id=$it") }

    private fun channel(mid: String) = LinkTarget.Channel("https://space.bilibili.com/$mid")

    private fun number(value: String?): String? = value?.takeIf(NUMBER::matches)

    private val NUMBER = Regex("\\d{1,20}")
    private val CODE = Regex("[A-Za-z0-9]{4,16}")
    private val VIDEO_ID = Regex("BV[A-Za-z0-9]{10}|[aA][vV]\\d{1,16}")
    private val LIST_TYPES = mapOf("season" to "space_collection", "series" to "space_series")
    private val LIST_PAGES = mapOf("collectiondetail" to "space_collection", "seriesdetail" to "space_series")
}

// The addresses of the web client, whatever the instance.
internal object TypeTypeLinks {
    fun target(url: HttpUrl, path: List<String>, follow: (String) -> LinkTarget?): LinkTarget? {
        val first = path.getOrNull(1)
        val second = path.getOrNull(2)
        return when (path.firstOrNull()) {
            "watch" -> video(url.queryParameter("v"), follow)
            "embed" -> video(first, follow)
            "shorts" -> youtubeVideo(first ?: url.queryParameter("v"))
            "channel" -> (channel(first, second) ?: url.queryParameter("url")?.let(follow) as? LinkTarget.Channel)
                ?.let { it.copy(section = SECTIONS[url.queryParameter("tab")] ?: it.section) }
            "playlist" -> playlist(url.queryParameter("list")) ?: url.queryParameter("url")?.let(follow) as? LinkTarget.Playlist
            "twitch" -> twitch(url, first, second, follow)
            else -> null
        }
    }

    private fun video(value: String?, follow: (String) -> LinkTarget?): LinkTarget? {
        val id = value.orEmpty()
        val address = when {
            id.startsWith("nicolive.") -> "https://nico.ms/${id.removePrefix("nicolive.")}"
            id.startsWith("bililive.") -> "https://live.bilibili.com/${id.removePrefix("bililive.")}"
            id.startsWith("BV") -> "https://www.bilibili.com/video/$id"
            else -> id
        }
        return youtubeVideo(id) ?: follow(address) as? LinkTarget.Video
    }

    private fun channel(provider: String?, id: String?): LinkTarget.Channel? = when {
        provider == null -> null
        provider == "bilibili" && NUMBER.matches(id.orEmpty()) -> LinkTarget.Channel("https://space.bilibili.com/$id")
        provider == "niconico" && NUMBER.matches(id.orEmpty()) -> LinkTarget.Channel("https://www.nicovideo.jp/user/$id")
        else -> (if (provider == "youtube") id.orEmpty() else provider).let { name ->
            when {
                YoutubeLinks.HANDLE.matches(name) -> LinkTarget.Channel("https://www.youtube.com/$name")
                YoutubeLinks.CHANNEL_ID.matches(name) -> LinkTarget.Channel("https://www.youtube.com/channel/$name")
                else -> null
            }
        }
    }

    private fun playlist(list: String?): LinkTarget? {
        val niconico = list?.let(NICONICO_LIST::matchEntire)?.destructured
        return when {
            list == null || UUID.matches(list) -> null
            niconico != null -> niconico.let { (kind, id) -> LinkTarget.Playlist("https://www.nicovideo.jp/$kind/$id") }
            YoutubeLinks.LIST_ID.matches(list) -> LinkTarget.Playlist("https://www.youtube.com/playlist?list=$list")
            else -> null
        }
    }

    private fun twitch(url: HttpUrl, page: String?, id: String?, follow: (String) -> LinkTarget?): LinkTarget? {
        val live = url.queryParameter("c") ?: id.takeIf { page == "channel" }
        val vod = url.queryParameter("v")
        val clip = url.queryParameter("clip")
        return when {
            live != null -> follow("https://www.twitch.tv/$live")
            vod != null -> follow("https://www.twitch.tv/videos/$vod")
            clip != null -> follow("https://clips.twitch.tv/$clip")
            page == "search" -> searchTerm(url.queryParameter("q"))?.let(LinkTarget::TwitchSearch)
            page == "category" && id != null -> follow("https://www.twitch.tv/directory/category/$id")
            page == "tag" && id != null -> follow("https://www.twitch.tv/directory/all/tags/$id")
            else -> null
        }
    }

    private val NUMBER = Regex("\\d{1,20}")
    private val SECTIONS = mapOf(
        "live" to ChannelSection.Live,
        "playlists" to ChannelSection.Playlists,
        "posts" to ChannelSection.Posts,
    )
    private val NICONICO_LIST = Regex("nico(mylist|series)\\.(\\d{1,12})")
    private val UUID = Regex("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)
}
