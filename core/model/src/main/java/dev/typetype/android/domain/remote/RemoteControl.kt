package dev.typetype.android.domain.remote

import kotlinx.coroutines.flow.Flow

// The TVs of the account that keep the TypeType TV app open, as the instance lists them for the phone remote.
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

// The screen the TV shows: the remote adapts its buttons to it.
enum class RemoteTvScreen(val wire: String) {
    Home("home"),
    Browse("browse"),
    Search("search"),
    Detail("detail"),
    Player("player"),
    Settings("settings"),
    Screensaver("screensaver"),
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
    data class Open(val url: String) : RemoteCommand
    data class Press(val key: RemoteKey) : RemoteCommand
    data class Type(val text: String) : RemoteCommand
    data class Rename(val name: String) : RemoteCommand
}

sealed interface RemoteTvEvent {
    data class State(val tv: RemoteTv) : RemoteTvEvent
    data object Gone : RemoteTvEvent
}

enum class RemoteSendResult { Sent, Offline, TooFast, Failed }

interface RemoteControlRepository {
    suspend fun tvs(): Result<List<RemoteTv>>

    suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult

    // The TV's state now, then every change, then Gone when it leaves; the flow ends after Gone.
    fun follow(deviceId: String): Flow<RemoteTvEvent>
}
