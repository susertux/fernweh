// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Listen-Widget: zeigt alle Reisen als Liste (RemoteViewsService). Tippen auf
 * eine Zeile oder das leere Widget öffnet die App (bzw. die jeweilige Reise).
 */
class TripListWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAll(context, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        // Auch ohne Countdown-Widget tickern, damit die Liste aktuell bleibt.
        WidgetScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        val manager = AppWidgetManager.getInstance(context.applicationContext)
        val otherIds = manager.getAppWidgetIds(
            ComponentName(context.applicationContext, CountdownWidgetProvider::class.java)
        )
        if (otherIds.isEmpty()) WidgetScheduler.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            updateAll(context)
            WidgetScheduler.scheduleNext(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        fun updateAll(context: Context, appWidgetIds: IntArray? = null) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = appWidgetIds ?: manager.getAppWidgetIds(
                ComponentName(appContext, TripListWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            for (id in ids) {
                val views = RemoteViews(appContext.packageName, R.layout.widget_list)
                val serviceIntent = Intent(appContext, WidgetListService::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                views.setRemoteAdapter(R.id.widget_list, serviceIntent)
                views.setEmptyView(R.id.widget_list, R.id.widget_list_empty)
                val openApp = PendingIntent.getActivity(
                    appContext,
                    0,
                    Intent(appContext, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setPendingIntentTemplate(R.id.widget_list, openApp)
                manager.updateAppWidget(id, views)
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }
    }
}
