package dev.typetype.android.data.stream

import dev.typetype.android.data.account.AccountScopeProvider
import dev.typetype.android.core.error.CodedFailure
import dev.typetype.android.core.url.percentEncode
import dev.typetype.android.data.network.PlaybackNetworkObserver
import dev.typetype.android.data.network.dto.AudioStreamItem
import dev.typetype.android.data.network.dto.PreviewFrameItem
import dev.typetype.android.data.network.dto.StreamResponse
import dev.typetype.android.data.network.dto.StreamSegmentItem
import dev.typetype.android.data.network.dto.SubtitleItem
import dev.typetype.android.data.network.dto.toDomainVideo
import dev.typetype.android.data.network.dto.VideoStreamItem
import dev.typetype.android.data.network.serverResponseException
import dev.typetype.android.domain.stream.Chapter
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.stream.StreamPlaybackContract
import dev.typetype.android.domain.stream.StreamAudioSource
import dev.typetype.android.domain.stream.StreamRepository
import dev.typetype.android.domain.stream.StreamStoryboard
import dev.typetype.android.domain.stream.StreamRequestScope
import dev.typetype.android.domain.stream.StreamVideoSource
import dev.typetype.android.domain.stream.isServerSabrAudioFormat
import dev.typetype.android.domain.stream.isServerSabrVideoFormat
import dev.typetype.android.domain.server.ServerRepository
import dev.typetype.android.domain.twitch.TwitchUrls
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Singleton
internal class StreamRepositoryImpl @Inject constructor(
    private val remoteSource: StreamRemoteSource,
    private val activeAccountScope: AccountScopeProvider,
    private val serverRepository: ServerRepository,
    private val networkMonitor: PlaybackNetworkObserver,
    private val twitch: TwitchStreamLoader,
    private val liveSabr: LiveSabrChoice,
) : StreamRepository {
    private val playbackPrefetchCache = PlaybackStreamPrefetchCache()

    override suspend fun loadStream(videoUrl: String): Result<Stream> =
        load(videoUrl, playbackBootstrap = false)

    override suspend fun loadPlaybackStream(videoUrl: String): Result<Stream> {
        val cached = cancellableStreamResult { prefetchedPlayback(videoUrl) }
            .getOrElse { return Result.failure(it) }
        return cached?.let(Result.Companion::success)
            ?: load(videoUrl, playbackBootstrap = true)
    }

    override suspend fun prefetchPlaybackStream(videoUrl: String): Result<Stream> {
        val cached = cancellableStreamResult { prefetchedPlayback(videoUrl) }
            .getOrElse { return Result.failure(it) }
        if (cached != null) return Result.success(cached)
        return load(videoUrl, playbackBootstrap = true).map { stream ->
            if (!stream.isLive && !stream.isLiveContent) {
                playbackPrefetchCache.put(videoUrl, stream)
            }
            stream
        }
    }

    override suspend fun loadPlaybackMetadata(videoUrl: String): Result<Stream>? =
        if (videoUrl.streamProvider() == StreamProvider.YouTube) loadStream(videoUrl) else null

    private suspend fun prefetchedPlayback(videoUrl: String): Stream? {
        val account = activeAccountScope.require()
        val server = serverRepository.getServer(account.serverId) ?: error("Instance not found")
        val requestScope = StreamRequestScope(
            serverId = account.serverId,
            accountId = account.accountId,
            baseUrl = server.baseUrl,
        )
        val cached = playbackPrefetchCache.get(videoUrl, requestScope)
        activeAccountScope.verify(account)
        return cached
    }

    private suspend fun load(
        videoUrl: String,
        playbackBootstrap: Boolean,
    ): Result<Stream> = cancellableStreamResult {
        TwitchUrls.parse(videoUrl)?.let { target -> return@cancellableStreamResult twitch.load(target) }
        val scope = activeAccountScope.require()
        val server = serverRepository.getServer(scope.serverId) ?: error("Instance not found")
        val provider = videoUrl.streamProvider()
        val response = withContext(Dispatchers.IO) {
            transientPlaybackRequest(
                pause = { delay(it) },
                network = networkMonitor,
                serverWait = TransientServerWait.Discovery,
            ) {
                remoteSource.load(scope, videoUrl, provider, playbackBootstrap)
            }
        }
        if (!response.isSuccessful) {
            throw serverResponseException(response)
        }
        val body = response.body() ?: error("Empty stream body")
        activeAccountScope.verify(scope)
        if (provider == StreamProvider.YouTube &&
            !body.hasPlayableSabrContract(server.baseUrl) &&
            !body.hasPlayableLiveContract(server.baseUrl)
        ) {
            throw SabrContractException()
        }
        val serverSabr = provider == StreamProvider.YouTube && body.hasPlayableSabrContract(server.baseUrl)
        val stream = body.toDomain(videoUrl, server.baseUrl, scope, provider, serverSabr)
        if (serverSabr && body.hasPlayableLiveContract(server.baseUrl) && !liveSabr.prefersSabr(stream)) {
            body.toDomain(videoUrl, server.baseUrl, scope, provider, serverSabr = false)
        } else {
            stream
        }
    }

    private fun StreamResponse.toDomain(
        videoUrl: String,
        baseUrl: String,
        scope: dev.typetype.android.data.account.AccountScope,
        provider: StreamProvider,
        serverSabr: Boolean,
    ): Stream {
        val serverYoutube = provider == StreamProvider.YouTube
        val pluginMedia = provider == StreamProvider.Generic
        val resolvedHlsUrl = resolvePlaybackUrl(baseUrl, hlsUrl).orEmpty()
        return Stream(
            playbackContract = if (serverSabr) {
                StreamPlaybackContract.ServerSabr
            } else {
                StreamPlaybackContract.ProviderMedia
            },
            id = id,
            title = title,
            uploaderName = uploaderName,
            uploaderAvatarUrl = resolvePlaybackUrl(baseUrl, uploaderAvatarUrl) ?: uploaderAvatarUrl,
            uploaderUrl = uploaderUrl,
            uploaderSubscriberCount = uploaderSubscriberCount,
            uploaderVerified = uploaderVerified,
            thumbnailUrl = resolvePlaybackUrl(baseUrl, thumbnailUrl) ?: thumbnailUrl,
            description = description,
            durationSeconds = duration,
            viewCount = viewCount,
            likeCount = likeCount,
            dislikeCount = dislikeCount,
            uploadedAtMillis = uploaded,
            hlsUrl = resolvedHlsUrl.takeIf { !serverSabr && it.isNotBlank() },
            dashMpdUrl = resolvePlaybackUrl(baseUrl, dashMpdUrl).takeUnless { serverSabr },
            progressiveUrl = pickBestProgressiveStream(baseUrl, videoStreams).takeUnless { serverSabr },
            // The server manifests only rebuild on-demand videos; a Bilibili or NicoNico live plays its own playlist.
            serverDashManifestUrl = serverManifestUrl(baseUrl, "streams/manifest", videoUrl)
                .takeUnless { serverSabr || serverYoutube || isLive || pluginMedia },
            serverHlsManifestUrl = hlsUrl.takeIf { !serverSabr && !serverYoutube && !isLive && !pluginMedia && it.isNotBlank() }
                ?.let { serverManifestUrl(baseUrl, "streams/hls-manifest", videoUrl) },
            serverSabrManifestUrl = resolveServerUrl(baseUrl, firstSabrManifestUrl()).takeIf { serverSabr },
            sabrVideoStreams = (videoOnlyStreams + videoStreams)
                .takeIf { serverSabr }
                .orEmpty()
                .filter {
                    it.deliveryMethod == SABR_DELIVERY_METHOD && it.itag > 0 &&
                        isServerSabrVideoFormat(it.codec)
                }
                .map { it.toDomainVideoSource(baseUrl) },
            sabrAudioStreams = audioStreams
                .takeIf { serverSabr }
                .orEmpty()
                .filter {
                    it.deliveryMethod == SABR_DELIVERY_METHOD && it.itag > 0 &&
                        isServerSabrAudioFormat(it.mimeType, it.codec)
                }
                .map { it.toDomainAudioSource(baseUrl) },
            requestScope = StreamRequestScope(scope.serverId, scope.accountId, baseUrl),
            muxedVideoStreams = videoStreams
                .takeUnless { serverSabr }
                .orEmpty()
                .filter { !it.isVideoOnly && it.deliveryMethod != SABR_DELIVERY_METHOD }
                .map { it.toDomainVideoSource(baseUrl) },
            videoOnlyStreams = (videoOnlyStreams + videoStreams.filter { it.isVideoOnly })
                .takeUnless { serverSabr }
                .orEmpty()
                .filter { it.deliveryMethod != SABR_DELIVERY_METHOD }
                .distinctBy { it.url }
                .map { it.toDomainVideoSource(baseUrl) },
            audioStreams = audioStreams
                .takeUnless { serverSabr }
                .orEmpty()
                .filter { it.deliveryMethod != SABR_DELIVERY_METHOD }
                .map { it.toDomainAudioSource(baseUrl) },
            originalAudioTrackId = originalAudioTrackId,
            preferredDefaultAudioTrackId = preferredDefaultAudioTrackId,
            subtitles = subtitles.mapIndexedNotNull { index, subtitle ->
                subtitle.toClientSubtitleSource(index)
            },
            storyboard = previewFrames
                .mapNotNull { it.toDomainStoryboard() }
                .let(::selectStoryboard),
            startPositionMillis = startPosition * 1000L,
            sponsorBlockSegments = sponsorBlockSegments.mapNotNull {
                it.toDomainSponsorBlockSegment(duration)
            },
            chapters = streamSegments.map { it.toChapter() },
            endScreenElements = endScreenElements.mapNotNull { it.toDomainEndScreenElement() },
            relatedStreams = relatedStreams.map { it.toDomainVideo() },
            isLive = isLive,
            isPostLive = isPostLive,
            isLiveContent = isLiveContent,
            requiresMembership = requiresMembership,
            category = category,
        )
    }

    private fun StreamResponse.firstSabrManifestUrl(): String? =
        (videoOnlyStreams + videoStreams).firstNotNullOfOrNull { item ->
            item.manifestUrl.takeIf { item.deliveryMethod == SABR_DELIVERY_METHOD }
        } ?: audioStreams.firstNotNullOfOrNull { item ->
            item.manifestUrl.takeIf { item.deliveryMethod == SABR_DELIVERY_METHOD }
        }

    private fun pickBestProgressiveStream(
        baseUrl: String,
        videoStreams: List<VideoStreamItem>,
    ): String? =
        videoStreams
            .filter { !it.isVideoOnly && it.url.isNotBlank() }
            .maxByOrNull { it.height }
            ?.let { resolvePlaybackUrl(baseUrl, it.url) }

    private fun selectStoryboard(storyboards: List<StreamStoryboard>): StreamStoryboard? =
        storyboards.filter { it.frameWidth >= TARGET_STORYBOARD_FRAME_WIDTH }
            .minByOrNull { it.frameWidth }
            ?: storyboards.maxByOrNull { it.frameWidth }

    private fun PreviewFrameItem.toDomainStoryboard(): StreamStoryboard? =
        StreamStoryboard(
            urls = urls.filter(String::isNotBlank),
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            totalCount = totalCount,
            durationPerFrameMillis = durationPerFrame.toLong(),
            framesPerPageX = framesPerPageX,
            framesPerPageY = framesPerPageY,
        ).takeIf { it.frameAt(0L) != null }

    private fun serverManifestUrl(baseUrl: String, path: String, videoUrl: String): String {
        val normalizedBaseUrl = baseUrl.trimEnd('/')
        val encoded = percentEncode(videoUrl)
        return "$normalizedBaseUrl/$path?url=$encoded"
    }

    private fun VideoStreamItem.toDomainVideoSource(baseUrl: String): StreamVideoSource = StreamVideoSource(
        url = if (deliveryMethod == SABR_DELIVERY_METHOD) {
            resolveServerUrl(baseUrl, manifestUrl).orEmpty()
        } else {
            resolvePlaybackUrl(baseUrl, url).orEmpty()
        },
        mimeType = mimeType,
        playbackMimeType = HLS_MIME_TYPE.takeIf { deliveryMethod == HLS_DELIVERY_METHOD },
        codec = codec,
        resolution = buildString {
            append("${resolvedHeight()}p")
            fps.takeIf { it > 0 }?.let { append(it) }
            if (resolution.contains("HDR", ignoreCase = true)) append(" HDR")
        },
        width = width.coerceAtLeast(0),
        height = resolvedHeight(),
        fps = fps,
        bitrate = bitrate,
        isVideoOnly = isVideoOnly,
        itag = itag,
    )

    private fun AudioStreamItem.toDomainAudioSource(baseUrl: String): StreamAudioSource = StreamAudioSource(
        url = if (deliveryMethod == SABR_DELIVERY_METHOD) {
            resolveServerUrl(baseUrl, manifestUrl).orEmpty()
        } else {
            resolvePlaybackUrl(baseUrl, url).orEmpty()
        },
        mimeType = mimeType,
        codec = codec,
        bitrate = bitrate,
        quality = quality,
        audioTrackId = audioTrackId,
        audioTrackName = audioTrackName,
        audioLocale = audioLocale,
        isOriginal = isOriginal,
        itag = itag,
    )

    private fun StreamSegmentItem.toChapter(): Chapter = Chapter(
        title = title,
        startMs = startTimeSeconds.toLong() * 1_000L,
        previewUrl = previewUrl,
    )

}

internal suspend fun <T> cancellableStreamResult(
    request: suspend () -> T,
): Result<T> = try {
    Result.success(request())
} catch (failure: CancellationException) {
    throw failure
} catch (failure: Throwable) {
    Result.failure(failure)
}

private const val SABR_DELIVERY_METHOD = "sabr"
private const val HLS_DELIVERY_METHOD = "hls"
private const val HLS_MIME_TYPE = "application/vnd.apple.mpegurl"
private const val TARGET_STORYBOARD_FRAME_WIDTH = 160

private fun VideoStreamItem.resolvedHeight(): Int =
    height.takeIf { it > 0 } ?: RESOLUTION_HEIGHT_PATTERN.find(resolution)?.groupValues?.get(1)?.toIntOrNull() ?: 0

private val RESOLUTION_HEIGHT_PATTERN = Regex("(\\d{3,4})")

private class SabrContractException :
    IllegalStateException("The server returned no playable SABR contract"),
    CodedFailure {
    override val failureCode: String = "youtube_sabr_unavailable"
    override val requestId: String? = null
    override val statusCode: Int? = null
}
