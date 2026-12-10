// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Aktualisiert das Widget alle 30 Sekunden über einen kettengesetzten Alarm
 * (minuten-genaue Anzeige, daher reicht das). Nach einem Neustart wird
 * die Kette über BOOT_COMPLETED neu gestartet.
 */
object WidgetScheduler {
    private const val INTERVAL_MILLIS = 30_000L
    private const val REQUEST_CODE = 4242

    fun updateWidgetsAndSchedule(context: Context) {
        val appContext = context.applicationContext
        val ids = AppWidgetManager.getInstance(appContext)
            .getAppWidgetIds(ComponentName(appContext, CountdownWidgetProvider::class.java))
        CountdownWidgetProvider.updateWidgets(appContext, ids)
        // Alarm-Kette nur laufen lassen, wenn auch wirklich ein Widget existiert.
        if (ids.isNotEmpty()) {
            scheduleNext(appContext)
        }
    }

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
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
