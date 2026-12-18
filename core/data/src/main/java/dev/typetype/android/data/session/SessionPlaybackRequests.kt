package dev.typetype.android.data.session

import dev.typetype.android.data.network.dto.SessionDeviceRequest
import dev.typetype.android.data.network.dto.SessionPlaybackRequest
import dev.typetype.android.domain.session.ActivePlaybackSnapshot

// A live has no duration: the server and the plugins that follow it read the missing duration as a live.
internal fun ActivePlaybackSnapshot.toRequest(device: SessionDeviceRequest): SessionPlaybackRequest =
    SessionPlaybackRequest(
        clientName = device.clientName,
        clientVersion = device.clientVersion,
        deviceId = device.deviceId,
        deviceName = device.deviceName,
        deviceType = device.deviceType,
        videoUrl = videoUrl,
        title = title,
        thumbnail = thumbnailUrl,
        channelName = channelName,
        channelUrl = channelUrl?.takeIf(String::isNotBlank),
        positionMs = positionMillis.coerceAtLeast(0L),
        durationMs = durationMillis?.takeIf { !isLive && it > 0L },
        isLive = isLive,
        playbackSpeed = playbackSpeed,
        paused = isPaused,
    )
