package dev.typetype.android.feature.shorts

import android.content.Context
import android.net.ConnectivityManager

internal fun Context.allowsShortsPlaybackPrefetch(): Boolean {
    val connectivityManager =
        getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    return allowsShortsPlaybackPrefetch(connectivityManager.restrictBackgroundStatus)
}

internal fun allowsShortsPlaybackPrefetch(restrictBackgroundStatus: Int): Boolean =
    restrictBackgroundStatus != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
