package dev.typetype.android

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import coil3.memoryCacheMaxSizePercentWhileInBackground
import coil3.disk.DiskCache
import okio.Path.Companion.toPath
import coil3.svg.SvgDecoder
import dagger.hilt.android.HiltAndroidApp
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dev.typetype.android.data.diagnostics.ApplicationLifecycleDiagnostics
import dev.typetype.android.data.network.ApiBaseUrlHolder
import javax.inject.Inject

@HiltAndroidApp
class TypeTypeApp : Application(), SingletonImageLoader.Factory, Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var lifecycleDiagnostics: ApplicationLifecycleDiagnostics

    @Inject
    lateinit var apiBaseUrlHolder: ApiBaseUrlHolder

    override fun onCreate() {
        super.onCreate()
        lifecycleDiagnostics.start()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        createTypeTypeImageLoader(context, apiBaseUrlHolder::resolveMediaPath)
}

internal fun createTypeTypeImageLoader(
    context: PlatformContext,
    resolveMediaPath: (String) -> String? = { null },
): ImageLoader =
    ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, IMAGE_MEMORY_CACHE_PERCENT)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("coil_image_cache").absolutePath.toPath())
                .maxSizeBytes(DISK_CACHE_MAX_BYTES)
                .build()
        }
        .memoryCacheMaxSizePercentWhileInBackground(BACKGROUND_CACHE_RETAINED_PERCENT)
        .components {
            add(InstanceMediaPathMapper(resolveMediaPath))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                add(AnimatedImageDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
            add(SvgDecoder.Factory())
        }
        .build()

private const val IMAGE_MEMORY_CACHE_PERCENT = 0.10
private const val BACKGROUND_CACHE_RETAINED_PERCENT = 0.50
private const val DISK_CACHE_MAX_BYTES = 100L * 1024 * 1024
