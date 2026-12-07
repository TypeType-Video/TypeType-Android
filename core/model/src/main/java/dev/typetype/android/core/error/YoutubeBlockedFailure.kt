package dev.typetype.android.core.error

// A video YouTube refuses to everyone: the server sends its YouTube page, and whether the instance can connect a
// Google account, which is what plays age-restricted and members-only videos.
interface YoutubeBlockedFailure {
    val youtubeUrl: String?
    val youtubeLoginAvailable: Boolean?
}
