// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import java.util.concurrent.TimeUnit

/**
 * Countdown-Zerlegung (Tage/Stunden/Minuten) als reine Logik — ohne
 * Android-Abhängigkeiten, damit sie per JUnit testbar ist.
 */
object Countdown {
    /** Restzeit zerlegt; [hours] und [minutes] sind die Reste nach Tagen bzw. Stunden. */
    data class Remaining(val days: Long, val hours: Long, val minutes: Long)

    fun remaining(departureMillis: Long, nowMillis: Long): Remaining {
        val diff = (departureMillis - nowMillis).coerceAtLeast(0L)
        return Remaining(
            days = TimeUnit.MILLISECONDS.toDays(diff),
            hours = TimeUnit.MILLISECONDS.toHours(diff) % 24,
            minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        )
    }

    /** Widget-Phase einer Reise (reine Logik, testbar). */
    enum class Phase { UPCOMING, ON_SITE, DEPARTED }

    /**
     * Phase zum Zeitpunkt [now]: UPCOMING vor Abflug, ON_SITE zwischen Abflug
     * und Rückflug (falls gesetzt), sonst DEPARTED.
     */
    fun phase(departureMillis: Long, returnMillis: Long, nowMillis: Long): Phase {
        if (nowMillis < departureMillis) return Phase.UPCOMING
        if (returnMillis > departureMillis && nowMillis < returnMillis) return Phase.ON_SITE
        return Phase.DEPARTED
    }
}
