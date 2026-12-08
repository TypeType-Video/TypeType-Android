package dev.typetype.android.feature.player.error

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri

// TypeType opens YouTube links itself, so the YouTube page of a video it cannot play opens in any other app.
internal fun Context.openOutsideTypeType(url: String) {
    val chooser = Intent.createChooser(Intent(Intent.ACTION_VIEW, url.toUri()), null)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, ownActivities())
    }
    try {
        startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
    }
}

@Suppress("DEPRECATION")
private fun Context.ownActivities(): Array<ComponentName> =
    packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES).activities.orEmpty()
        .map { ComponentName(packageName, it.name) }
        .toTypedArray()
