// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Aktualisiert Countdown- und Listen-Widgets alle 30 Sekunden über einen
 * kettengesetzten Alarm. Die Kette läuft nur, solange mindestens ein Widget
 * einer der beiden Arten existiert.
 */
object WidgetScheduler {
    private const val INTERVAL_MILLIS = 30_000L
    private const val REQUEST_CODE = 4242

    fun updateWidgetsAndSchedule(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val countdownIds = manager.getAppWidgetIds(
            ComponentName(appContext, CountdownWidgetProvider::class.java)
        )
        val listIds = manager.getAppWidgetIds(
            ComponentName(appContext, TripListWidgetProvider::class.java)
        )
        CountdownWidgetProvider.updateWidgets(appContext, countdownIds)
        TripListWidgetProvider.updateAll(appContext, listIds)
        scheduleNext(appContext)
    }

    fun hasWidgets(context: Context): Boolean {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val countdownIds = manager.getAppWidgetIds(
            ComponentName(appContext, CountdownWidgetProvider::class.java)
        )
        val listIds = manager.getAppWidgetIds(
            ComponentName(appContext, TripListWidgetProvider::class.java)
        )
        return hasWidgets(countdownIds, listIds)
    }

    internal fun hasWidgets(countdownIds: IntArray, listIds: IntArray): Boolean =
        countdownIds.isNotEmpty() || listIds.isNotEmpty()

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        if (!hasWidgets(appContext)) {
            cancel(appContext)
            return
        }
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = tickPendingIntent(appContext, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val triggerAt = System.currentTimeMillis() + INTERVAL_MILLIS
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms() ->
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            else ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = tickPendingIntent(appContext, PendingIntent.FLAG_NO_CREATE)
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun tickPendingIntent(context: Context, flags: Int): PendingIntent? {
        val intent = Intent(context, CountdownWidgetProvider::class.java)
            .setAction(CountdownWidgetProvider.ACTION_TICK)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
