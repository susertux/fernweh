// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context

/**
 * Kompakte Status-Zeile für die Listenansicht (z. B. „Noch 5 Tage · 07:23“).
 * Nutzt die reine Phasen-Logik aus [Countdown.phase].
 */
object WidgetStatus {

    fun line(context: Context, trip: Trip, now: Long): String {
        return when (Countdown.phase(trip.departureMillis, trip.returnMillis, now)) {
            Countdown.Phase.UPCOMING ->
                CountdownFormatter.countdown(
                    context,
                    Countdown.remaining(trip.departureMillis, now)
                )
            Countdown.Phase.ON_SITE ->
                CountdownFormatter.onSite(
                    context,
                    Countdown.remaining(trip.returnMillis, now)
                )
            Countdown.Phase.DEPARTED -> {
                val start = trip.returnMillis.takeIf { it > trip.departureMillis } ?: trip.departureMillis
                val since = Countdown.remaining(now, start)
                val sinceText = context.resources.getQuantityString(
                    R.plurals.days_since, since.days.toInt(), since.days
                )
                context.getString(
                    if (start == trip.returnMillis) R.string.widget_since_back else R.string.widget_since_trip,
                    sinceText
                )
            }
        }
    }
}
