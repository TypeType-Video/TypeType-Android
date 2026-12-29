package dev.typetype.android.data.remote

import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.RemoteCommandBody
import dev.typetype.android.data.network.dto.RemoteQueuedVideoBody
import dev.typetype.android.data.network.dto.RemoteTvDto
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import dev.typetype.android.domain.remote.RemoteTvScreen
import dev.typetype.android.domain.remote.RemoteTvVideo
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody

@Singleton
class RemoteControlRepositoryImpl @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
    private val json: Json,
    private val presence: RemoteTvPresence,
) : RemoteControlRepository {
    override val tvKnown: Flow<Boolean> = presence.known

    override suspend fun tvs(): Result<List<RemoteTv>> = runCatchingIo {
        val response = api().tvs()
        if (!response.isSuccessful) throw IOException("Remote TVs request failed (HTTP ${response.code()})")
        response.body().orEmpty().map(RemoteTvDto::toDomain).also { presence.seen(it.isNotEmpty()) }
    }

    override suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult = try {
        val code = api().send(deviceId, command.toBody()).code()
        when {
            code in 200..299 -> RemoteSendResult.Sent
            code == 404 -> RemoteSendResult.Offline
            code == 429 -> RemoteSendResult.TooFast
            else -> RemoteSendResult.Failed
        }
    } catch (_: IOException) {
        RemoteSendResult.Failed
    } catch (_: IllegalStateException) {
        RemoteSendResult.Failed
    }

    override fun follow(deviceId: String): Flow<RemoteTvEvent> = flow {
        val response = api().events(deviceId)
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            emit(RemoteTvEvent.Gone)
            return@flow
        }
        val body = response.body() ?: return@flow emit(RemoteTvEvent.Gone)
        body.use {
            coroutineScope {
                val closer = launch { closeOnCancel(it) }
                try {
                    val parser = RemoteSseParser()
                    val source = it.source()
                    while (true) {
                        val line = source.readUtf8Line() ?: break
                        val (name, data) = parser.accept(line.removeSuffix("\r")) ?: continue
                        when (name) {
                            "state" -> decode(data)?.let { tv -> emit(RemoteTvEvent.State(tv)) }
                            "gone" -> {
                                emit(RemoteTvEvent.Gone)
                                break
                            }
                        }
                    }
                } finally {
                    closer.cancel()
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun api() = apiHolder.requireRemote(activeAccountScope.require())

    private fun decode(data: String): RemoteTv? = try {
        json.decodeFromString(RemoteTvDto.serializer(), data).toDomain()
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private suspend fun closeOnCancel(body: ResponseBody) {
        try {
            awaitCancellation()
        } finally {
            body.close()
        }
    }
}

private inline fun <T> runCatchingIo(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (failure: IOException) {
    Result.failure(failure)
} catch (failure: IllegalStateException) {
    Result.failure(failure)
} catch (failure: SerializationException) {
    Result.failure(failure)
}

internal fun RemoteTvDto.toDomain() = RemoteTv(
    deviceId = deviceId,
    name = name.ifBlank { deviceId },
    screen = RemoteTvScreen.from(screen),
    video = video?.takeIf { it.url.isNotBlank() }?.let { RemoteTvVideo(it.url, it.title, it.channel, it.thumbnail.ifBlank { null }) },
    positionMs = positionMs,
    durationMs = durationMs,
    playing = playing,
)

internal fun RemoteCommand.toBody(): RemoteCommandBody = when (this) {
    RemoteCommand.Play -> RemoteCommandBody("play")
    RemoteCommand.Pause -> RemoteCommandBody("pause")
    RemoteCommand.Wake -> RemoteCommandBody("wake")
    is RemoteCommand.Seek -> RemoteCommandBody("seek", positionMs = positionMs)
    is RemoteCommand.Skip -> RemoteCommandBody("skip", skipMs = deltaMs)
    is RemoteCommand.Open -> RemoteCommandBody("open", url = url, positionMs = positionMs)
    is RemoteCommand.Press -> RemoteCommandBody("key", key = key.wire)
    is RemoteCommand.Type -> RemoteCommandBody("text", text = text)
    is RemoteCommand.Rename -> RemoteCommandBody("rename", name = name)
    is RemoteCommand.Queue -> RemoteCommandBody(
        if (next) "queue_next" else "queue",
        video = RemoteQueuedVideoBody(video.url, video.title, video.channel, video.thumbnailUrl, video.durationSeconds),
    )
}

internal class RemoteSseParser {
    private var name = "message"
    private val data = StringBuilder()

    fun accept(line: String): Pair<String, String>? {
        when {
            line.isEmpty() -> {
                if (data.isEmpty()) return null
                val event = name to data.toString()
                name = "message"
                data.clear()
                return event
            }
            line.startsWith(":") -> Unit
            line.startsWith("event:") -> name = line.removePrefix("event:").trim()
            line.startsWith("data:") -> {
                if (data.isNotEmpty()) data.append('\n')
                data.append(line.removePrefix("data:").removePrefix(" "))
            }
        }
        return null
    }
}
