package dev.typetype.android.feature.menu

import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.actions.VideoMarks
import dev.typetype.android.domain.feed.Video
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoMenuScopeTest {
    @Test
    fun `wrapped video uses canonical favorite and watch later state`() {
        val source = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val scope = VideoMenuScope(
            watchedUrls = emptySet(),
            blockedVideoUrls = emptySet(),
            blockedChannelUrls = emptySet(),
            blockedKeywords = emptySet(),
            liked = setOf(source),
            watchLater = setOf(source),
            onAction = { _, _ -> },
        )
        val wrapped = video(
            "https://beta.typetype.video/api/proxy?url=" +
                "https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ",
        )

        assertTrue(scope.stateFor(wrapped).isLiked)
        assertTrue(scope.stateFor(wrapped).isInWatchLater)
        assertFalse(scope.stateFor(wrapped).isWatched)
    }

    @Test
    fun `watched videos leave the subscriptions feed only when the profile asks`() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        fun scope(hide: Boolean) = VideoMenuScope(
            watchedUrls = setOf(url),
            blockedVideoUrls = emptySet(),
            blockedChannelUrls = emptySet(),
            blockedKeywords = emptySet(),
            visibility = ContentVisibility(hideWatchedSubscriptionVideos = hide),
            liked = emptySet(),
            watchLater = emptySet(),
            onAction = { _, _ -> },
        )

        assertTrue(scope(hide = true).isHiddenFromSubscriptions(video(url)))
        assertFalse(scope(hide = false).isHiddenFromSubscriptions(video(url)))
        assertFalse(scope(hide = true).isHidden(video(url)))
    }

    @Test
    fun `a hidden video leaves only the list it was hidden from`() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        fun scope(place: HiddenPlace) = VideoMenuScope(
            watchedUrls = emptySet(),
            blockedVideoUrls = emptySet(),
            blockedChannelUrls = emptySet(),
            blockedKeywords = emptySet(),
            liked = emptySet(),
            marks = VideoMarks(disliked = setOf(url), hidden = mapOf(place to setOf(url))),
            watchLater = emptySet(),
            onAction = { _, _ -> },
        )
        val video = video("https://youtu.be/dQw4w9WgXcQ")

        assertTrue(scope(HiddenPlace.Subscriptions).isHiddenFromSubscriptions(video))
        assertFalse(scope(HiddenPlace.Subscriptions).isHiddenFromContinue(video))
        assertTrue(scope(HiddenPlace.Continue).isHiddenFromContinue(video))
        assertFalse(scope(HiddenPlace.Continue).isHiddenFromSubscriptions(video))
        assertFalse(scope(HiddenPlace.Continue).isHidden(video))
        assertTrue(scope(HiddenPlace.Continue).stateFor(video).isDisliked)
    }

    private fun video(url: String) = Video(
        id = "dQw4w9WgXcQ",
        url = url,
        title = "Video",
        thumbnailUrl = "",
        uploaderName = "Channel",
        uploaderUrl = "https://channel",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 60,
        isLive = false,
        viewCount = 1,
        uploadedAtMillis = 1,
        isShortFormContent = false,
        shortDescription = null,
    )
}
