// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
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
        if (intent.action != TripNotifications.ACTION_FIRE) return

        val appContext = context.applicationContext
        val tripId = intent.getLongExtra(TripNotifications.EXTRA_TRIP_ID, 0L)
        val trip = TripStorage.getTrips(appContext).find { it.id == tripId }

        // Reise existiert noch und Abflug steht noch aus -> posten.
        if (trip != null && trip.departureMillis > System.currentTimeMillis()) {
            postNotification(appContext, trip)
        }
        TripNotifications.reschedule(appContext)
    }

    private fun postNotification(context: Context, trip: Trip) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        TripNotifications.ensureChannel(context)

        val departure = SimpleDateFormatHolder.format(trip.departureMillis)
        val notification = NotificationCompat.Builder(context, TripNotifications.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_title))
            .setContentText(context.getString(R.string.notif_text, displayName(context, trip), departure))
            .setContentIntent(openAppIntent(context))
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
