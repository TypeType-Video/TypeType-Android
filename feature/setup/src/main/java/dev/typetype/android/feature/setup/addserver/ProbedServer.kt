package dev.typetype.android.feature.setup.addserver

import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.setup.ProbeResult
import java.util.UUID

internal fun ProbeResult.toServer(): Server = Server(
    id = UUID.randomUUID().toString(),
    baseUrl = normalizedUrl,
    displayName = name,
    addedAt = System.currentTimeMillis(),
    tagline = tagline,
    version = version,
    revision = revision,
    apiVersion = apiVersion,
    logoUrl = logoUrl,
    bannerUrl = bannerUrl,
    supportedServices = supportedServices,
    minAndroidClientVersion = minAndroidClientVersion,
    registrationAllowed = registrationAllowed,
    guestAllowed = guestAllowed,
    localLoginEnabled = localLoginEnabled,
    oidcEnabled = oidcEnabled,
    oidcProviderName = oidcProviderName,
    oidcAutoRedirect = oidcAutoRedirect,
    youtubeRemoteLoginSupported = youtubeRemoteLoginSupported,
    youtubeRemoteLoginEnabled = youtubeRemoteLoginEnabled,
    youtubeRemoteLoginReady = youtubeRemoteLoginReady,
    youtubeRemoteLoginUnavailableReason = youtubeRemoteLoginUnavailableReason,
    rss = rss,
    push = push,
    recommender = recommender,
    twitchEnabled = twitchEnabled,
)

internal fun ProbeResult.toFoundInstance() = FoundInstance(
    name = name,
    tagline = tagline,
    version = version,
    guestAllowed = guestAllowed,
)
