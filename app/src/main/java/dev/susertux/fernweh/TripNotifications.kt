// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import androidx.core.content.edit
import java.util.Calendar

/**
 * Erinnerungen an Abflüge: pro Reise ein eigener Alarm für den konfigurierten
 * Trigger. Snooze-Klick und Snooze-Alarm verwenden getrennte Actions.
 */
object TripNotifications {
    const val CHANNEL_ID = "trip_reminders"
    const val ACTION_FIRE = "dev.susertux.fernweh.ACTION_FIRE_NOTIFICATION"
    const val ACTION_SNOOZE = "dev.susertux.fernweh.ACTION_SNOOZE_NOTIFICATION"
    const val ACTION_SNOOZE_FIRE = "dev.susertux.fernweh.ACTION_SNOOZE_FIRE_NOTIFICATION"
    const val EXTRA_TRIP_ID = "trip_id"

    private const val REQUEST_CODE = 8484
    private const val SNOOZE_REQUEST_CODE = 8485
    private const val SNOOZE_BUTTON_REQUEST_CODE = 8486
    const val DAY_MILLIS = 86_400_000L
    internal const val NOTIFICATION_ID = 0

    private const val PREFS_NAME = "trip_notifications"
    private const val KEY_SCHEDULED_IDS = "scheduled_trip_ids"

    /** Snooze-Alarm für eine Reise auf [snoozeAt] setzen (eigener PendingIntent). */
    fun snooze(context: Context, tripId: Long, snoozeAt: Long) {
        val appContext = context.applicationContext
        val trip = TripStorage.getTrips(appContext).firstOrNull { it.id == tripId }
        if (!snoozeAllowed(trip, snoozeAt, System.currentTimeMillis())) return
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = snoozePendingIntent(appContext, tripId, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        schedule(alarmManager, snoozeAt, pendingIntent)
        saveScheduledIds(appContext, scheduledIds(appContext) + tripId)
    }

    internal fun snoozeButtonPendingIntent(context: Context, tripId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            SNOOZE_BUTTON_REQUEST_CODE,
            Intent(context, TripNotificationReceiver::class.java)
                .setAction(ACTION_SNOOZE)
                .setData(notificationUri("snooze-button", tripId))
                .putExtra(EXTRA_TRIP_ID, tripId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Trigger-Zeitpunkt einer Reise (Abflug minus X Tage) oder null, wenn aus. */
    fun triggerAt(trip: Trip): Long? =
        if (trip.notifyDaysBefore < 0 || trip.departureMillis <= 0L) null
        else trip.departureMillis - trip.notifyDaysBefore * DAY_MILLIS

    /** True, wenn der Trigger fällig ist und die Erinnerung am Abflug bzw. Abflugtag noch passt. */
    internal fun shouldNotify(trip: Trip, now: Long): Boolean {
        val trigger = triggerAt(trip) ?: return false
        if (trigger > now) return false
        return trip.departureMillis > now ||
            (trip.notifyDaysBefore == 0 && isSameDay(trip.departureMillis, now))
    }

    private fun isSameDay(first: Long, second: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = first }
        val b = Calendar.getInstance().apply { timeInMillis = second }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    /** Snooze nur für vorhandene Reisen mit aktiver Erinnerung, in der Zukunft und vor Abflug. */
    internal fun snoozeAllowed(trip: Trip?, snoozeAt: Long, now: Long): Boolean =
        trip != null && triggerAt(trip) != null && snoozeAt > now && snoozeAt < trip.departureMillis

    internal fun notificationTag(tripId: Long): String = "trip_$tripId"

    internal fun cancelNotification(context: Context, tripId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notificationTag(tripId), NOTIFICATION_ID)
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    /** Plant alle zukünftigen Trigger pro Reise und entfernt zuvor alle alten Fire-/Snooze-Alarme. */
    fun reschedule(context: Context) {
        val appContext = context.applicationContext
        cancel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val scheduled = mutableSetOf<Long>()
        for (trip in TripStorage.getTrips(appContext)) {
            val trigger = triggerAt(trip) ?: continue
            if (trigger <= now) continue
            val pendingIntent = firePendingIntent(appContext, trip.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
            schedule(alarmManager, trigger, pendingIntent)
            scheduled += trip.id
        }
        saveScheduledIds(appContext, scheduled)
    }

    /** Entfernt aktuelle und Legacy-Fire-/Snooze-Alarme. */
    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelLegacyAlarm(appContext, alarmManager, REQUEST_CODE, ACTION_FIRE)
        cancelLegacyAlarm(appContext, alarmManager, SNOOZE_REQUEST_CODE, ACTION_SNOOZE)
        for (tripId in scheduledIds(appContext)) {
            firePendingIntent(appContext, tripId, PendingIntent.FLAG_NO_CREATE)?.let {
                alarmManager.cancel(it)
            }
            snoozePendingIntent(appContext, tripId, PendingIntent.FLAG_NO_CREATE)?.let {
                alarmManager.cancel(it)
            }
        }
        saveScheduledIds(appContext, emptySet())
    }

    /** Vorgängerversionen hatten keine Data-URI und würden sonst nach dem Update weiter alarmieren. */
    private fun cancelLegacyAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        action: String
    ) {
        val intent = Intent(context, TripNotificationReceiver::class.java).setAction(action)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
    }

    private fun schedule(alarmManager: AlarmManager, triggerAt: Long, pendingIntent: PendingIntent) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms() ->
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            else ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun firePendingIntent(context: Context, tripId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(notificationUri("fire", tripId))
            .putExtra(EXTRA_TRIP_ID, tripId)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun snoozePendingIntent(context: Context, tripId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(ACTION_SNOOZE_FIRE)
            .setData(notificationUri("snooze", tripId))
            .putExtra(EXTRA_TRIP_ID, tripId)
        return PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationUri(kind: String, tripId: Long): Uri =
        Uri.Builder()
            .scheme("fernweh")
            .authority("notification")
            .appendPath(kind)
            .appendPath(tripId.toString())
            .build()

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun scheduledIds(context: Context): Set<Long> =
        prefs(context).getStringSet(KEY_SCHEDULED_IDS, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()

    private fun saveScheduledIds(context: Context, ids: Set<Long>) {
        prefs(context).edit {
            putStringSet(KEY_SCHEDULED_IDS, ids.map { it.toString() }.toSet())
        }
    }
}
