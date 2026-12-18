package dev.typetype.android.domain.appupdate

import java.io.File

interface AppUpdateInstaller {
    // False for builds that a published release cannot replace.
    val canReplaceThisApp: Boolean

    fun isAllowed(): Boolean
    fun askPermission()
    suspend fun validate(file: File, release: AppUpdateRelease)
    fun open(file: File)
}
