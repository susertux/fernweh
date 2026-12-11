// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.content.Context

/**
 * Kompakte Status-Zeile für die Listenansicht (z. B. „Noch 5 Tage · 07:23“).
 * Nutzt die reine Phasen-Logik aus [Countdown.phase].
 */
object WidgetStatus {

    fun line(context: Context, trip: Trip, now: Long): String {
        val days = { millis: Long ->
            val r = Countdown.remaining(millis, now)
            context.resources.getQuantityString(R.plurals.days, r.days.toInt(), r.days)
        }
        return when (Countdown.phase(trip.departureMillis, trip.returnMillis, now)) {
            Countdown.Phase.UPCOMING -> {
                val r = Countdown.remaining(trip.departureMillis, now)
                val daysText = days(trip.departureMillis)
                if (r.days >= 1L) {
                    context.getString(R.string.widget_countdown_format, daysText, r.hours, r.minutes)
                } else {
                    context.getString(R.string.widget_countdown_hm_format, r.hours, r.minutes)
                }
            }
            Countdown.Phase.ON_SITE ->
                context.getString(R.string.widget_on_site_format, days(trip.returnMillis))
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
