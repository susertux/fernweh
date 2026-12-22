// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.RequiresApi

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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Ab API 31: Zeilen direkt als RemoteCollectionItems (RemoteViewsService nicht nötig).
                    views.setRemoteAdapter(R.id.widget_list, buildCollectionItems(appContext))
                } else {
                    setLegacyAdapter(views, appContext, id)
                }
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
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                notifyLegacy(manager, ids)
            }
        }

        /** API 31+: alle Zeilen direkt einbetten. */
        @RequiresApi(Build.VERSION_CODES.S)
        private fun buildCollectionItems(context: Context): RemoteViews.RemoteCollectionItems {
            val trips = TripStorage.getTrips(context).sortedBy { it.departureMillis }
            val builder = RemoteViews.RemoteCollectionItems.Builder()
                .setViewTypeCount(1)
                .setHasStableIds(true)
            for (trip in trips) {
                builder.addItem(trip.id, WidgetListService.buildItemViews(context, trip))
            }
            return builder.build()
        }

        @Suppress("DEPRECATION")
        private fun setLegacyAdapter(views: RemoteViews, context: Context, appWidgetId: Int) {
            val serviceIntent = Intent(context, WidgetListService::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)
        }

        @Suppress("DEPRECATION")
        private fun notifyLegacy(manager: AppWidgetManager, ids: IntArray) {
            for (id in ids) {
                manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
            }
        }
    }
}
