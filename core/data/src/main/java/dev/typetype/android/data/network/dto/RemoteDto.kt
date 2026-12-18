package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class RemoteTvDto(
    val deviceId: String,
    val name: String = "",
    val screen: String = "home",
    val video: RemoteVideoDto? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val playing: Boolean = false,
)

@Serializable
data class RemoteVideoDto(val url: String = "", val title: String = "", val channel: String = "", val thumbnail: String = "")

@Serializable
data class RemoteCommandBody(
    val kind: String,
    val positionMs: Long? = null,
    val skipMs: Long? = null,
    val url: String? = null,
    val key: String? = null,
    val text: String? = null,
    val name: String? = null,
    val video: RemoteQueuedVideoBody? = null,
)

@Serializable
data class RemoteQueuedVideoBody(
    val url: String,
    val title: String,
    val channel: String,
    val thumbnail: String,
    val durationSeconds: Long,
)
