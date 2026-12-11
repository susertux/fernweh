// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * Postet die Abflug-Erinnerung für die im Intent genannte Reise und setzt
 * danach den nächsten Alarm ([TripNotifications.reschedule]).
 */
class TripNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val tripId = intent.getLongExtra(TripNotifications.EXTRA_TRIP_ID, 0L)
        when (intent.action) {
            TripNotifications.ACTION_FIRE -> {
                val trip = TripStorage.getTrips(appContext).find { it.id == tripId }
                // Reise existiert noch und Abflug steht noch aus -> posten.
                if (trip != null && trip.departureMillis > System.currentTimeMillis()) {
                    postNotification(appContext, trip)
                }
                TripNotifications.reschedule(appContext)
            }
            TripNotifications.ACTION_SNOOZE -> {
                // „+1 Tag“: Notification weg, Alarm auf morgen gleiche Zeit.
                val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(tripId.toInt())
                TripNotifications.snooze(
                    appContext, tripId,
                    System.currentTimeMillis() + TripNotifications.DAY_MILLIS
                )
            }
        }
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
        val daysText = context.resources.getQuantityString(R.plurals.days, r.days.toInt(), r.days)
        val countdown = if (r.days >= 1L) {
            context.getString(R.string.widget_countdown_format, daysText, r.hours, r.minutes)
        } else {
            context.getString(R.string.widget_countdown_hm_format, r.hours, r.minutes)
        }
        val departure = SimpleDateFormatHolder.format(trip.departureMillis)
        val snoozeIntent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(TripNotifications.ACTION_SNOOZE)
            .putExtra(TripNotifications.EXTRA_TRIP_ID, trip.id)
        val snoozePending = PendingIntent.getBroadcast(
            context,
            1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
        manager.notify(trip.id.toInt(), notification)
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
