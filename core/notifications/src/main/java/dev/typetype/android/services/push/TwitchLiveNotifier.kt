package dev.typetype.android.services.push

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.typetype.android.R
import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.domain.notifications.NotificationItem
import dev.typetype.android.domain.push.PushPayload
import dev.typetype.android.services.notifications.LocalNotificationSeenStore
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class LiveAlert(
    val channelUrl: String,
    val channelName: String,
    val title: String,
    val avatarUrl: String,
    val startedAtMillis: Long,
) {
    val key: String get() = twitchLiveKey(channelUrl, startedAtMillis)

    companion object {
        fun of(payload: PushPayload) =
            LiveAlert(payload.videoUrl, payload.channelName, payload.title, payload.channelAvatarUrl, payload.publishedAt)

        fun of(item: NotificationItem) =
            LiveAlert(item.channelUrl, item.channelName, item.title, item.channelAvatarUrl, item.publishedAtMillis)
    }
}

fun twitchLiveKey(channelUrl: String, startedAtMillis: Long): String =
    "twitch:${channelUrl.trim().lowercase()}:$startedAtMillis"

// Lives get their own Android channel, so a viewer can silence them without losing new videos.
@Singleton
class TwitchLiveNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val thumbnails: NotificationThumbnails,
    private val seenStore: LocalNotificationSeenStore,
) {
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun notify(scope: AccountScope, alert: LiveAlert, fromPush: Boolean): NotificationPostResult {
        val id = alert.key.hashCode()
        val result = post(id, build(alert, id, avatar = null))
        if (result != NotificationPostResult.Posted) return result
        background.launch {
            if (fromPush) seenStore.record(scope, listOf(alert.key), seeded = seenStore.state(scope).seeded)
            val avatar = thumbnails.load(scope, alert.avatarUrl) ?: return@launch
            if (isShowing(id)) post(id, build(alert, id, avatar))
        }
        return result
    }

    private fun post(id: Int, notification: Notification): NotificationPostResult {
        val manager = context.getSystemService(NotificationManager::class.java)
            ?: return NotificationPostResult.Failed
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) manager.createNotificationChannel(channel())
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return NotificationPostResult.NotificationsDisabled
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
        ) {
            return NotificationPostResult.ChannelBlocked
        }
        return try {
            manager.notify(id, notification)
            NotificationPostResult.Posted
        } catch (_: SecurityException) {
            NotificationPostResult.PermissionDenied
        }
    }

    private fun build(alert: LiveAlert, id: Int, avatar: Bitmap?): Notification {
        val watch = URLEncoder.encode(alert.channelUrl, StandardCharsets.UTF_8.name())
        val open = Intent(Intent.ACTION_VIEW, "typetype://watch?v=$watch".toUri()).setPackage(context.packageName)
        val title = context.getString(R.string.notifications_twitch_live, alert.channelName)
        val platform = NotificationPlatform.Twitch
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentIntent(PendingIntent.getActivity(context, id, open, PENDING_FLAGS))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentTitle(title)
            .setContentText(alert.title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.title))
            .setLargeIcon(avatar?.withPlatformBadge(context, platform) ?: platform.badge(context))
            .setSubText(context.getString(platform.nameRes))
            .setColor(platform.color)
            .build()
    }

    private fun isShowing(id: Int): Boolean =
        context.getSystemService(NotificationManager::class.java)?.activeNotifications?.any { it.id == id } ?: false

    @RequiresApi(Build.VERSION_CODES.O)
    private fun channel() = NotificationChannel(
        CHANNEL_ID,
        context.getString(R.string.twitch_live_notification_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
    )

    private companion object {
        const val CHANNEL_ID = "twitch_live"
        const val PENDING_FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
