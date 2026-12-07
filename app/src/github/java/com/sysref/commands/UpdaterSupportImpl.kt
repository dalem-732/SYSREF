package com.sysref.commands

import android.app.Activity
import com.sysref.commands.update.AppUpdater

internal object FlavorUpdaterSupport : UpdaterSupport {
    private var updater: AndroidUpdater? = null

    override fun create(activity: Activity): AppUpdater =
        updater ?: AndroidUpdater(activity).also { updater = it }

    override fun onResume() {
        updater?.resumePendingInstall()
    }
}
