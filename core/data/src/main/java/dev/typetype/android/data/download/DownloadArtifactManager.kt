package dev.typetype.android.data.download

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.core.net.toUri
import dev.typetype.android.domain.download.DownloadStatus
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadArtifactManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun enqueue(
        baseUrl: String,
        serverJobId: String,
        fileName: String,
        title: String,
    ): Long {
        val url = "${baseUrl.trimEnd('/')}/downloader/jobs/$serverJobId/artifact?download=1"
        val request = DownloadManager.Request(url.toUri())
            .setTitle(title.ifBlank { fileName })
            .setDescription(fileName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        } else {
            request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        return manager().enqueue(request)
    }

    fun status(downloadId: Long): Pair<DownloadStatus, Int?> = state(downloadId).let { it.status to it.percent }

    /** Status, progress and weight in one question to the system. */
    fun state(downloadId: Long): DownloadArtifactState =
        manager().query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val (status, percent) = DownloadManagerCursorReader.status(
                cursor = cursor,
                statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS),
                bytesIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                totalIndex = totalIndex,
            )
            DownloadArtifactState(status, percent, DownloadManagerCursorReader.totalBytes(cursor, totalIndex))
        } ?: DownloadArtifactState(DownloadStatus.Failed, null, null)

    fun open(downloadId: Long, fileName: String) {
        val uri = manager().getUriForDownloadedFile(downloadId) ?: error("Download is not ready")
        val type = downloadMediaTypeOf(fileName) ?: manager().getMimeTypeForDownloadedFile(downloadId)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, type)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun remove(downloadId: Long) {
        manager().remove(downloadId)
    }

    private fun manager(): DownloadManager =
        context.getSystemService(DownloadManager::class.java) ?: error("Download manager unavailable")
}

data class DownloadArtifactState(val status: DownloadStatus, val percent: Int?, val bytes: Long?)
