// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat

/** Postet fällige Abflug-Erinnerungen und setzt danach die übrigen Alarme neu. */
class TripNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val tripId = intent.getLongExtra(TripNotifications.EXTRA_TRIP_ID, 0L)
        val now = System.currentTimeMillis()
        when (intent.action) {
            TripNotifications.ACTION_FIRE, TripNotifications.ACTION_SNOOZE_FIRE ->
                fireAndReschedule(appContext, tripId, now)
            TripNotifications.ACTION_SNOOZE -> {
                TripNotifications.cancelNotification(appContext, tripId)
                TripNotifications.snooze(
                    appContext, tripId,
                    now + TripNotifications.DAY_MILLIS
                )
            }
        }
    }

    private fun fireAndReschedule(context: Context, tripId: Long, now: Long) {
        val trip = TripStorage.getTrips(context).find { it.id == tripId }
        if (trip != null && TripNotifications.shouldNotify(trip, now)) {
            postNotification(context, trip)
        }
        TripNotifications.reschedule(context)
    }

    private fun postNotification(context: Context, trip: Trip) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        TripNotifications.ensureChannel(context)

        val now = System.currentTimeMillis()
        val r = Countdown.remaining(trip.departureMillis, now)
        val countdown = CountdownFormatter.countdown(context, r)
        val departure = SimpleDateFormatHolder.format(trip.departureMillis)
        val snoozePending = TripNotifications.snoozeButtonPendingIntent(context, trip.id)
        val notification = NotificationCompat.Builder(context, TripNotifications.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_title))
            .setContentText(
                context.getString(
                    R.string.notif_text_countdown, displayName(context, trip), departure, countdown
                )
            )
            .setContentIntent(openAppIntent(context))
            .addAction(0, context.getString(R.string.notif_snooze), snoozePending)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(TripNotifications.notificationTag(trip.id), TripNotifications.NOTIFICATION_ID, notification)
    }

    private fun displayName(context: Context, trip: Trip): String =
        trip.name.ifBlank { context.getString(R.string.default_trip) }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

/** Gemeinsames Datums-/Zeitformat (Receiver-Kontext, statisch gehalten). */
private object SimpleDateFormatHolder {
    private val format = java.text.SimpleDateFormat("dd.MM.yyyy, HH:mm", java.util.Locale.GERMANY)
    fun format(millis: Long): String = format.format(millis)
}
