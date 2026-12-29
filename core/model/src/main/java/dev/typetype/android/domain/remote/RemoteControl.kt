package dev.typetype.android.domain.remote

import kotlinx.coroutines.flow.Flow

data class RemoteTv(
    val deviceId: String,
    val name: String,
    val screen: RemoteTvScreen,
    val video: RemoteTvVideo?,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
)

data class RemoteTvVideo(val url: String, val title: String, val channel: String, val thumbnailUrl: String?)

enum class RemoteTvScreen(val wire: String) {
    Home("home"),
    Browse("browse"),
    Search("search"),
    Detail("detail"),
    Player("player"),
    Settings("settings"),
    Screensaver("screensaver"),

    /** The app is closed and opens by itself on the first video it is sent. */
    Standby("standby"),
    ;

    companion object {
        fun from(wire: String): RemoteTvScreen = entries.firstOrNull { it.wire == wire } ?: Home
    }
}

enum class RemoteKey(val wire: String) {
    Up("up"),
    Down("down"),
    Left("left"),
    Right("right"),
    Ok("ok"),
    Back("back"),
    Home("home"),
    VolumeUp("volume_up"),
    VolumeDown("volume_down"),
    Mute("mute"),
}

sealed interface RemoteCommand {
    data object Play : RemoteCommand
    data object Pause : RemoteCommand
    data object Wake : RemoteCommand
    data class Seek(val positionMs: Long) : RemoteCommand
    data class Skip(val deltaMs: Long) : RemoteCommand
    /** Without [positionMs] the TV resumes the video by itself. */
    data class Open(val url: String, val positionMs: Long? = null) : RemoteCommand
    data class Press(val key: RemoteKey) : RemoteCommand
    data class Type(val text: String) : RemoteCommand
    data class Rename(val name: String) : RemoteCommand
    data class Queue(val video: RemoteQueuedVideo, val next: Boolean) : RemoteCommand
}

data class RemoteQueuedVideo(
    val url: String,
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
)

sealed interface RemoteTvEvent {
    data class State(val tv: RemoteTv) : RemoteTvEvent
    data object Gone : RemoteTvEvent
}

enum class RemoteSendResult { Sent, Offline, TooFast, Failed }

interface RemoteControlRepository {
    /** True once a TV has answered for this account; it costs no request. */
    val tvKnown: Flow<Boolean>

    suspend fun tvs(): Result<List<RemoteTv>>

    suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult

    fun follow(deviceId: String): Flow<RemoteTvEvent>
}
