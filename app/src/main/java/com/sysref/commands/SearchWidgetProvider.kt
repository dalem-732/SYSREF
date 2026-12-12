package com.sysref.commands

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Home-screen search bar. Tapping the prompt opens SYSREF on the search screen with the cursor
 * in the query field; ★ opens the favorites. Static: no updates, no background work.
 */
class SearchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_search).apply {
            setOnClickPendingIntent(R.id.widget_search, searchIntent(context))
            setOnClickPendingIntent(R.id.widget_favorites, favoritesIntent(context))
        }
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    private fun searchIntent(context: Context): PendingIntent = openApp(context, REQUEST_SEARCH) {
        putExtra("screen", "search")
        putExtra(MainActivity.EXTRA_FOCUS, true)
    }

    private fun favoritesIntent(context: Context): PendingIntent = openApp(context, REQUEST_FAVORITES) {
        putExtra("screen", "search")
        putExtra("favorites", true)
    }

    private fun openApp(context: Context, requestCode: Int, extras: Intent.() -> Unit): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            // A distinct action per button, so the two PendingIntents are not merged into one.
            action = "com.sysref.commands.widget.$requestCode"
            // Start fresh so MainActivity reads the extras in onCreate even if SYSREF is already open.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            extras()
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val REQUEST_SEARCH = 1
        const val REQUEST_FAVORITES = 2
    }
}
