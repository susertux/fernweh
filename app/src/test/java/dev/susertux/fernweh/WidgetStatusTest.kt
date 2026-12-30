// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetStatusTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `Vor Ort unter 24 Stunden zeigt Stunden und Minuten`() {
        val now = 1_800_000_000_000L
        val trip = Trip(
            id = 1,
            name = "Kurzurlaub",
            departureMillis = now - TimeUnit.HOURS.toMillis(1),
            returnMillis = now + TimeUnit.HOURS.toMillis(5) + TimeUnit.MINUTES.toMillis(7)
        )

        assertEquals("Noch 05:07 vor Ort", WidgetStatus.line(context, trip, now))
    }

    @Test
    fun `Abgereiste Reise enthaelt kein doppeltes Seit`() {
        val now = 1_800_000_000_000L
        val trip = Trip(
            id = 2,
            name = "Vergangen",
            departureMillis = now - TimeUnit.DAYS.toMillis(3)
        )

        val line = WidgetStatus.line(context, trip, now)

        assertEquals("Seit 3 Tagen unterwegs", line)
        assertFalse(line.contains("Seit seit", ignoreCase = true))
    }
}
