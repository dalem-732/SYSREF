package com.sysref.commands

import android.app.Activity
import com.sysref.commands.update.AppUpdater

/** F-Droid build: no update check, F-Droid updates the app itself. */
internal object FlavorUpdaterSupport : UpdaterSupport {
    override fun create(activity: Activity): AppUpdater? = null
    override fun onResume() = Unit
}
