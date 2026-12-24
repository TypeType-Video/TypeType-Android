package dev.typetype.android.domain.appupdate

data class WhatsNew(val versionName: String, val notes: String, val inviteSupport: Boolean)

interface WhatsNewRepository {
    suspend fun pending(): WhatsNew?

    suspend fun markSeen(supportInvited: Boolean)
}

object WhatsNewPolicy {
    private const val SUPPORT_INVITE_INTERVAL_MILLIS = 30L * 24 * 60 * 60 * 1000

    fun shouldShow(seenVersionCode: Long?, installedVersionCode: Long, updatedInstall: Boolean): Boolean =
        if (seenVersionCode == null) updatedInstall else installedVersionCode > seenVersionCode

    fun inviteSupport(lastInviteMillis: Long, nowMillis: Long): Boolean =
        nowMillis - lastInviteMillis >= SUPPORT_INVITE_INTERVAL_MILLIS
}
