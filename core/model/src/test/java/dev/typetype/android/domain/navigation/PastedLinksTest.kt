package dev.typetype.android.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PastedLinksTest {
    private fun opens(target: LinkTarget, vararg links: String) =
        links.forEach { assertEquals(it, target, PastedLinks.resolve(it)) }

    private fun video(url: String) = LinkTarget.Video(url)

    private fun channel(url: String) = LinkTarget.Channel(url)

    private fun playlist(url: String) = LinkTarget.Playlist(url)

    @Test
    fun youtubeLinks() {
        opens(
            video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabcdefghij123456",
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ",
            "youtu.be/dQw4w9WgXcQ?t=42",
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
        opens(channel("https://www.youtube.com/@Handle"), "https://www.youtube.com/@Handle/streams", "youtube.com/@Handle")
        opens(
            channel("https://www.youtube.com/channel/UCrPseYLGpNygVi34QpGNqpA"),
            "https://m.youtube.com/channel/UCrPseYLGpNygVi34QpGNqpA",
        )
        opens(channel("https://www.youtube.com/c/name"), "https://www.youtube.com/c/name")
        opens(channel("https://www.youtube.com/elevenchars"), "https://www.youtube.com/elevenchars")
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
        opens(LinkTarget.ShortLink("AbC123x"), "https://b23.tv/AbC123x", "【标题】 https://b23.tv/AbC123x")
    }

    @Test
    fun niconicoLinks() {
        opens(
            video("https://www.nicovideo.jp/watch/sm9"),
            "https://www.nicovideo.jp/watch/sm9?from=1",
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
        opens(channel("https://ch.nicovideo.jp/some-channel"), "https://ch.nicovideo.jp/some-channel")
    }

    @Test
    fun twitchLinks() {
        opens(
            channel("https://www.twitch.tv/somechannel"),
            "https://www.twitch.tv/SomeChannel",
            "twitch.tv/somechannel",
            "https://player.twitch.tv/?channel=somechannel&parent=a.example",
        )
        opens(
            video("https://www.twitch.tv/videos/2928081988"),
            "https://www.twitch.tv/videos/2928081988?t=1h2m3s",
            "https://www.twitch.tv/somechannel/video/2928081988",
        )
        opens(
            video("https://clips.twitch.tv/NiceIronicTomato-abc"),
            "https://clips.twitch.tv/NiceIronicTomato-abc",
            "https://www.twitch.tv/somechannel/clip/NiceIronicTomato-abc",
        )
    }

    @Test
    fun typeTypeLinks() {
        val web = "https://my.instance.example"
        opens(
            video("https://www.youtube.com/watch?v=qWOUpSXS63Y"),
            "$web/watch?v=qWOUpSXS63Y&t=90",
            "my.instance.example/watch?v=qWOUpSXS63Y",
            "$web/shorts/qWOUpSXS63Y",
            "$web/embed/qWOUpSXS63Y",
            "$web/watch?v=https%3A%2F%2Fyoutu.be%2FqWOUpSXS63Y",
        )
        opens(video("https://www.bilibili.com/video/BV1xx411c7mD?p=3"), "$web/watch?v=BV1xx411c7mD%3Fp%3D3")
        opens(video("https://live.bilibili.com/7734200"), "$web/watch?v=bililive.7734200")
        opens(video("https://live.nicovideo.jp/watch/lv345123"), "$web/watch?v=nicolive.lv345123")
        opens(channel("https://www.youtube.com/@Handle"), "$web/channel/youtube/@Handle?tab=live", "$web/channel/@Handle")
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
        opens(video("https://www.twitch.tv/videos/2928081988"), "$web/twitch/watch?v=2928081988&t=3")
    }

    @Test
    fun ordinarySearchesStaySearches() {
        listOf(
            "cats", "sm", "small talk", "sm9 review", "av", "AV1", "AC/DC", "node.js", "1/2", "dQw4w9WgXcQ",
            "https://example.com/page", "https://example.com/watch?v=", "https://www.youtube.com/feed/trending",
            "https://youtu.be/dQw4w9WgXcQ or https://youtu.be/aaaaaaaaaaa",
            "https://youtube.com.evil.example/playlist", "https://",
        ).forEach { assertNull(it, PastedLinks.resolve(it)) }
    }
}
