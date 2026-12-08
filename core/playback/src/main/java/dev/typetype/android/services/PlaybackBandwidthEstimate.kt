package dev.typetype.android.services

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.upstream.BandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.typetype.android.data.network.PlaybackNetworkMonitor
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(UnstableApi::class)
class PlaybackBandwidthEstimate @Inject constructor(
    @ApplicationContext context: Context,
    private val networkMonitor: PlaybackNetworkMonitor,
) {
    private val measured = MeasuredBandwidth()

    // ExoPlayer reports every media transfer, SABR included, to this process-wide meter.
    private val listener = BandwidthMeter.EventListener { elapsedMs, bytesTransferred, bitrateEstimate ->
        measured.add(networkMonitor.snapshot().generation, elapsedMs.toLong(), bytesTransferred, bitrateEstimate)
    }

    init {
        DefaultBandwidthMeter.getSingletonInstance(context)
            .addEventListener(Handler(Looper.getMainLooper()), listener)
    }

    fun bitsPerSecond(): Long? = measured.bitsPerSecond(networkMonitor.snapshot().generation)
}

// DefaultBandwidthMeter keeps announcing its starting guess from the network type until it has seen 2 s or
// 512 KiB of transfers; only estimates past that point are measurements of this connection.
internal class MeasuredBandwidth {
    private var networkGeneration = -1L
    private var elapsedMs = 0L
    private var bytes = 0L
    private var estimate: Long? = null

    @Synchronized
    fun add(generation: Long, sampleElapsedMs: Long, sampleBytes: Long, bitrateEstimate: Long) {
        if (generation != networkGeneration) {
            networkGeneration = generation
            elapsedMs = 0L
            bytes = 0L
            estimate = null
        }
        if (sampleElapsedMs <= 0L || sampleBytes <= 0L) return
        elapsedMs += sampleElapsedMs
        bytes += sampleBytes
        if (elapsedMs >= MEASURED_AFTER_MS || bytes >= MEASURED_AFTER_BYTES) {
            estimate = bitrateEstimate.takeIf { it > 0L }
        }
    }

    @Synchronized
    fun bitsPerSecond(generation: Long): Long? = estimate.takeIf { generation == networkGeneration }

    private companion object {
        const val MEASURED_AFTER_MS = 2_000L
        const val MEASURED_AFTER_BYTES = 512L * 1024L
    }
}
