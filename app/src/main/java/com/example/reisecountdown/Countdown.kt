// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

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
}
