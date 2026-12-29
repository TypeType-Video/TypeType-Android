package dev.typetype.android.core.ui.links

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri

/** Leaves the app for [link], even when Android would hand it back to TypeType. */
fun Context.openOutside(link: String) {
    val view = Intent(Intent.ACTION_VIEW, link.toUri())
    val handler = packageManager.resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    if (handler == packageName) return openInAnotherApp(link)
    try {
        startActivity(view)
    } catch (_: ActivityNotFoundException) {
    }
}

/** Lets the viewer choose the app, without TypeType: it opens YouTube links itself. */
fun Context.openInAnotherApp(link: String) {
    val chooser = Intent.createChooser(Intent(Intent.ACTION_VIEW, link.toUri()), null)
    chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, ownActivities())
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
