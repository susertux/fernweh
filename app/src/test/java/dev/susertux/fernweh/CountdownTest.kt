// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class CountdownTest {

    @Test
    fun `zerlegt Restzeit in Tage Stunden Minuten`() {
        val now = 1_700_000_000_000L
        val departure = now + TimeUnit.DAYS.toMillis(2) +
            TimeUnit.HOURS.toMillis(5) + TimeUnit.MINUTES.toMillis(7)
        val r = Countdown.remaining(departure, now)
        assertEquals(2L, r.days)
        assertEquals(5L, r.hours)
        assertEquals(7L, r.minutes)
    }

    @Test
    fun `negative Restzeit wird auf Null geklemmt`() {
        val now = 1_700_000_000_000L
        val r = Countdown.remaining(now - 1, now)
        assertEquals(Countdown.Remaining(0, 0, 0), r)
        val r0 = Countdown.remaining(now, now)
        assertEquals(Countdown.Remaining(0, 0, 0), r0)
    }

    @Test
    fun `vertauschte Argumente ergeben Count-Up seit einem Zeitpunkt`() {
        // Count-Up: vergangene Zeit seit Abflug = remaining(now, abflug)
        val departure = 1_700_000_000_000L
        val now = departure + TimeUnit.DAYS.toMillis(3) +
            TimeUnit.HOURS.toMillis(4) + TimeUnit.MINUTES.toMillis(9)
        val r = Countdown.remaining(now, departure)
        assertEquals(3L, r.days)
        assertEquals(4L, r.hours)
        assertEquals(9L, r.minutes)
    }

    @Test
    fun `phase UPCOMING vor Abflug`() {
        assertEquals(Countdown.Phase.UPCOMING, Countdown.phase(departureMillis = 1000L, returnMillis = 5000L, nowMillis = 999L))
    }

    @Test
    fun `phase ON_SITE zwischen Abflug und Rückflug`() {
        assertEquals(Countdown.Phase.ON_SITE, Countdown.phase(departureMillis = 1000L, returnMillis = 5000L, nowMillis = 3000L))
    }

    @Test
    fun `phase DEPARTED nach Rückflug bzw ohne Rückflug nach Abflug`() {
        assertEquals(Countdown.Phase.DEPARTED, Countdown.phase(1000L, 5000L, 5000L))
        assertEquals(Countdown.Phase.DEPARTED, Countdown.phase(1000L, 0L, 1001L))
    }

    @Test
    fun `rundet Minuten ab`() {
        val now = 0L
        // 1 Tag, 0 h, 0 min plus 30 Sekunden -> 1 Tag, 0 h, 0 min
        val departure = TimeUnit.DAYS.toMillis(1) + 30_000L
        val r = Countdown.remaining(departure, now)
        assertEquals(1L, r.days)
        assertEquals(0L, r.hours)
        assertEquals(0L, r.minutes)
    }
}
