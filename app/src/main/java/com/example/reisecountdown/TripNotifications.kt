// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Erinnerung an den Abflug: je Reise konfigurierbar (am Abflugtag bzw.
 * X Tage vorher). Legt pro Aufruf genau einen zukünftigen Alarm für den
 * frühesten fälligen Trigger an; der Receiver postet die Notification und
 * setzt den nächsten Alarm. Neu aufgesetzt nach Änderungen an Reisen und
 * nach Geräte-Neustart.
 */
object TripNotifications {
    const val CHANNEL_ID = "trip_reminders"
    const val ACTION_FIRE = "dev.susertux.fernweh.ACTION_FIRE_NOTIFICATION"
    const val ACTION_SNOOZE = "dev.susertux.fernweh.ACTION_SNOOZE_NOTIFICATION"
    const val EXTRA_TRIP_ID = "trip_id"

    private const val REQUEST_CODE = 8484
    private const val SNOOZE_REQUEST_CODE = 8485
    const val DAY_MILLIS = 86_400_000L

    /** Snooze-Alarm für eine Reise auf [triggerAt] setzen (eigener PendingIntent). */
    fun snooze(context: Context, tripId: Long, triggerAt: Long) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = snoozePendingIntent(appContext, tripId, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms() ->
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            else ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun snoozePendingIntent(context: Context, tripId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(ACTION_SNOOZE)
            .putExtra(EXTRA_TRIP_ID, tripId)
        return PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Trigger-Zeitpunkt einer Reise (Abflug minus X Tage) oder null, wenn aus. */
    fun triggerAt(trip: Trip): Long? =
        if (trip.notifyDaysBefore < 0 || trip.departureMillis <= 0L) null
        else trip.departureMillis - trip.notifyDaysBefore * DAY_MILLIS

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    /**
     * Setzt den Alarm für den frühesten zukünftigen Trigger; ohne künftige
     * Trigger wird ein bestehender Alarm entfernt.
     */
    fun reschedule(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = TripStorage.getTrips(appContext)
            .mapNotNull { trip -> triggerAt(trip)?.takeIf { it > System.currentTimeMillis() }?.let { trip to it } }
            .minByOrNull { it.second }
        if (next == null) {
            cancel(appContext)
            return
        }
        val (trip, triggerAt) = next
        val pendingIntent = firePendingIntent(appContext, trip.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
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
        val pendingIntent = firePendingIntent(appContext, 0L, PendingIntent.FLAG_NO_CREATE)
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun firePendingIntent(context: Context, tripId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_TRIP_ID, tripId)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
