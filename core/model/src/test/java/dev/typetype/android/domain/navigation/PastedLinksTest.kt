package dev.typetype.android.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PastedLinksTest {
    private fun opens(target: LinkTarget, vararg links: String) =
        links.forEach { assertEquals(it, target, PastedLinks.resolve(it)) }

    private fun video(url: String, startSeconds: Long? = null) = LinkTarget.Video(url, startSeconds?.times(1000))

    private fun channel(url: String, section: ChannelSection? = null) = LinkTarget.Channel(url, section)

    private fun playlist(url: String) = LinkTarget.Playlist(url)

    @Test
    fun youtubeLinks() {
        opens(
            video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabcdefghij123456",
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ",
            "youtu.be/dQw4w9WgXcQ",
            "https://www.youtube.com/?v=dQw4w9WgXcQ",
            "https://www.youtube.com/attribution_link?u=%2Fwatch%3Fv%3DdQw4w9WgXcQ%26feature%3Dshare",
            "https://www.youtube.com/shorts/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ",
            "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/redirect?q=https%3A%2F%2Fyoutu.be%2FdQw4w9WgXcQ",
        )
        opens(
            playlist("https://www.youtube.com/playlist?list=PLabcdefghij123456"),
            "https://www.youtube.com/playlist?list=PLabcdefghij123456&si=x",
            "https://www.youtube.com/embed/videoseries?list=PLabcdefghij123456",
        )
        opens(channel("https://www.youtube.com/@Handle"), "https://www.youtube.com/@Handle/videos", "youtube.com/@Handle")
        opens(
            channel("https://www.youtube.com/channel/UCrPseYLGpNygVi34QpGNqpA"),
            "https://m.youtube.com/channel/UCrPseYLGpNygVi34QpGNqpA",
        )
        opens(channel("https://www.youtube.com/c/name"), "https://www.youtube.com/c/name")
        opens(channel("https://www.youtube.com/elevenchars"), "https://www.youtube.com/elevenchars")
    }

    @Test
    fun youtubeStartTimesTabsAndSearches() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        opens(video(url, 90), "https://youtu.be/dQw4w9WgXcQ?t=90", "$url&t=1m30s", "$url&t=90s", "$url#t=90")
        opens(video(url, 120), "$url&t=2m", "https://www.youtube.com/redirect?q=https%3A%2F%2Fyoutu.be%2FdQw4w9WgXcQ%3Ft%3D120")
        opens(video(url), "$url&t=<script>", "$url&t=")
        opens(channel("https://www.youtube.com/@Handle", ChannelSection.Live), "https://www.youtube.com/@Handle/streams")
        opens(channel("https://www.youtube.com/c/name", ChannelSection.Playlists), "https://www.youtube.com/c/name/playlists")
        opens(channel("https://www.youtube.com/@Handle", ChannelSection.Posts), "https://www.youtube.com/@Handle/community")
        opens(LinkTarget.Search("lofi hip hop", 0), "https://www.youtube.com/results?search_query=lofi+hip+hop")
        opens(LinkTarget.Search("#minecraft", 0), "https://www.youtube.com/hashtag/minecraft")
    }

    @Test
    fun bilibiliLinks() {
        opens(
            video("https://www.bilibili.com/video/BV1xx411c7mD"),
            "https://www.bilibili.com/video/BV1xx411c7mD/?spm_id_from=333",
            "https://m.bilibili.com/video/BV1xx411c7mD",
            "https://player.bilibili.com/player.html?bvid=BV1xx411c7mD",
            "https://b23.tv/BV1xx411c7mD",
            "BV1xx411c7mD",
        )
        opens(video("https://www.bilibili.com/video/BV1xx411c7mD?p=3"), "https://www.bilibili.com/video/BV1xx411c7mD?p=3")
        opens(video("https://www.bilibili.com/video/av170001"), "av170001", "https://www.bilibili.com/video/av170001")
        opens(video("https://live.bilibili.com/7734200"), "https://live.bilibili.com/7734200?session=1")
        opens(
            channel("https://space.bilibili.com/546195"),
            "https://space.bilibili.com/546195",
            "https://m.bilibili.com/space/546195",
            "https://space.bilibili.com/546195/video",
        )
        opens(
            playlist("https://www.bilibili.com/medialist/play/546195?business=space_collection&business_id=1903592"),
            "https://space.bilibili.com/546195/lists/1903592?type=season",
            "https://space.bilibili.com/546195/channel/collectiondetail?sid=1903592",
        )
        opens(LinkTarget.Search("鬼畜", 5), "https://search.bilibili.com/all?keyword=%E9%AC%BC%E7%95%9C")
        opens(LinkTarget.ShortLink("AbC123x"), "https://b23.tv/AbC123x", "【标题】 https://b23.tv/AbC123x")
    }

    @Test
    fun niconicoLinks() {
        opens(
            video("https://www.nicovideo.jp/watch/sm9"),
            "https://www.nicovideo.jp/watch/sm9?ref=1",
            "https://sp.nicovideo.jp/watch/sm9",
            "https://nico.ms/sm9",
            " SM9 ",
        )
        opens(
            video("https://live.nicovideo.jp/watch/lv345123"),
            "https://live.nicovideo.jp/watch/lv345123",
            "https://nico.ms/lv345123",
        )
        opens(channel("https://www.nicovideo.jp/user/9937126"), "https://www.nicovideo.jp/user/9937126/video")
        opens(
            playlist("https://www.nicovideo.jp/mylist/20661414"),
            "https://www.nicovideo.jp/user/9937126/mylist/20661414",
            "https://nico.ms/mylist/20661414",
        )
        opens(playlist("https://www.nicovideo.jp/series/213751"), "https://www.nicovideo.jp/series/213751")
        opens(
            channel("https://ch.nicovideo.jp/some-channel"),
            "https://ch.nicovideo.jp/some-channel",
            "https://ch.nicovideo.jp/some-channel/video",
        )
        opens(video("https://www.nicovideo.jp/watch/sm9", 75), "https://www.nicovideo.jp/watch/sm9?from=75")
        opens(LinkTarget.Search("VOCALOID", 6), "https://www.nicovideo.jp/tag/VOCALOID", "https://sp.nicovideo.jp/search/VOCALOID?sort=h")
    }

    @Test
    fun twitchLinks() {
        opens(
            channel("https://www.twitch.tv/somechannel"),
            "https://www.twitch.tv/SomeChannel",
            "twitch.tv/somechannel",
            "https://player.twitch.tv/?channel=somechannel&parent=a.example",
            "https://www.twitch.tv/somechannel/videos?filter=all",
            "https://m.twitch.tv/somechannel/about",
            "https://www.twitch.tv/popout/somechannel/chat",
        )
        opens(
            video("https://www.twitch.tv/videos/2928081988"),
            "https://www.twitch.tv/videos/2928081988",
            "https://www.twitch.tv/somechannel/video/2928081988",
        )
        opens(
            video("https://clips.twitch.tv/NiceIronicTomato-abc"),
            "https://clips.twitch.tv/NiceIronicTomato-abc",
            "https://www.twitch.tv/somechannel/clip/NiceIronicTomato-abc",
            "https://clips.twitch.tv/embed?clip=NiceIronicTomato-abc&parent=a.example",
        )
        opens(video("https://www.twitch.tv/videos/2928081988", 3723), "https://www.twitch.tv/videos/2928081988?t=1h2m3s")
        opens(LinkTarget.TwitchCategory("just-chatting"), "https://www.twitch.tv/directory/category/just-chatting")
        opens(LinkTarget.TwitchSearch("Just Chatting"), "https://www.twitch.tv/directory/game/Just%20Chatting")
        opens(LinkTarget.TwitchSearch("Speedrun"), "https://www.twitch.tv/directory/all/tags/Speedrun")
        opens(LinkTarget.TwitchSearch("speedrun"), "https://www.twitch.tv/search?term=speedrun")
    }

    @Test
    fun typeTypeLinks() {
        val web = "https://my.instance.example"
        opens(
            video("https://www.youtube.com/watch?v=qWOUpSXS63Y"),
            "$web/watch?v=qWOUpSXS63Y",
            "my.instance.example/watch?v=qWOUpSXS63Y",
            "$web/shorts/qWOUpSXS63Y",
            "$web/embed/qWOUpSXS63Y",
            "$web/watch?v=https%3A%2F%2Fyoutu.be%2FqWOUpSXS63Y",
        )
        opens(video("https://www.bilibili.com/video/BV1xx411c7mD?p=3"), "$web/watch?v=BV1xx411c7mD%3Fp%3D3")
        opens(video("https://live.bilibili.com/7734200"), "$web/watch?v=bililive.7734200")
        opens(video("https://live.nicovideo.jp/watch/lv345123"), "$web/watch?v=nicolive.lv345123")
        opens(video("https://www.youtube.com/watch?v=qWOUpSXS63Y", 90), "$web/watch?v=qWOUpSXS63Y&t=90")
        opens(channel("https://www.youtube.com/@Handle"), "$web/channel/youtube/@Handle", "$web/channel/@Handle")
        opens(channel("https://www.youtube.com/@Handle", ChannelSection.Live), "$web/channel/youtube/@Handle?tab=live")
        opens(LinkTarget.TwitchCategory("just-chatting"), "$web/twitch/category/just-chatting")
        opens(LinkTarget.TwitchSearch("cats"), "$web/twitch/search?q=cats")
        opens(channel("https://space.bilibili.com/546195"), "$web/channel/bilibili/546195")
        opens(
            channel("https://ch.nicovideo.jp/some-channel"),
            "$web/channel?url=https%3A%2F%2Fch.nicovideo.jp%2Fsome-channel",
        )
        opens(playlist("https://www.nicovideo.jp/mylist/20661414"), "$web/playlist?list=nicomylist.20661414")
        opens(
            playlist("https://www.youtube.com/playlist?list=PLabcdefghij123456"),
            "$web/playlist?list=PLabcdefghij123456",
        )
        opens(channel("https://www.twitch.tv/somechannel"), "$web/twitch/watch?c=somechannel")
        opens(video("https://www.twitch.tv/videos/2928081988", 3), "$web/twitch/watch?v=2928081988&t=3")
    }

    @Test
    fun aTappedLinkOfAnotherSiteIsNotTakenForTypeType() {
        val tapped = { link: String -> PastedLinks.resolve(link) { it == "my.instance.example" } }
        assertNull(tapped("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(tapped("https://www.youtube.com/redirect?q=https%3A%2F%2Fexample.com%2Fwatch%3Fv%3DdQw4w9WgXcQ"))
        assertEquals(video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), tapped("https://my.instance.example/watch?v=dQw4w9WgXcQ"))
        assertEquals(video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), tapped("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun aRedirectLeadsStraightToItsPage() {
        val redirect = "https://www.youtube.com/redirect?event=video&q="
        assertEquals("https://example.com/a", PastedLinks.withoutRedirect("${redirect}https%3A%2F%2Fexample.com%2Fa"))
        assertEquals("${redirect}javascript%3Aalert(1)", PastedLinks.withoutRedirect("${redirect}javascript%3Aalert(1)"))
        assertEquals("https://example.com/redirect?q=https://a.example", PastedLinks.withoutRedirect("https://example.com/redirect?q=https://a.example"))
    }

    @Test
    fun ordinarySearchesStaySearches() {
        listOf(
            "cats", "sm", "small talk", "sm9 review", "av", "AV1", "AC/DC", "node.js", "1/2", "dQw4w9WgXcQ",
            "https://example.com/page", "https://example.com/watch?v=", "https://www.youtube.com/feed/trending",
            "https://www.youtube.com/results", "https://www.youtube.com/attribution_link?u=//evil.example/a",
            "https://www.twitch.tv/directory", "https://www.twitch.tv/activate/x", "https://example.com/search?q=cats",
            "https://youtu.be/dQw4w9WgXcQ or https://youtu.be/aaaaaaaaaaa",
            "https://youtube.com.evil.example/playlist", "https://",
        ).forEach { assertNull(it, PastedLinks.resolve(it)) }
    }
}
