// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CountdownFormatterTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `Unter 24 Stunden wird auch kompakt HH MM angezeigt`() {
        val remaining = Countdown.Remaining(days = 0L, hours = 5L, minutes = 7L)

        assertEquals("Noch 05:07", CountdownFormatter.countdown(context, remaining))
        assertEquals("Noch 05:07", CountdownFormatter.countdown(context, remaining, compact = true))
    }

    @Test
    fun `Ab einem Tag bleiben Kompakt und Vollformat erhalten`() {
        val remaining = Countdown.Remaining(days = 2L, hours = 5L, minutes = 7L)

        assertEquals("Noch 2 Tage · 05:07", CountdownFormatter.countdown(context, remaining))
        assertEquals("Noch 2 Tage", CountdownFormatter.countdown(context, remaining, compact = true))
    }

    @Test
    fun `Vor Ort ab einem Tag bleibt die Tagesangabe erhalten`() {
        val remaining = Countdown.Remaining(days = 2L, hours = 5L, minutes = 7L)

        assertEquals("Noch 2 Tage vor Ort", CountdownFormatter.onSite(context, remaining))
    }
}
