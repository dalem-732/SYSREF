package com.sysref.commands

import android.app.Activity
import com.sysref.commands.update.AppUpdater

/** Per-flavor wiring of the in-app updater: GitHub build yes, F-Droid build no (null). */
internal interface UpdaterSupport {
    fun create(activity: Activity): AppUpdater?
    fun onResume()
}
