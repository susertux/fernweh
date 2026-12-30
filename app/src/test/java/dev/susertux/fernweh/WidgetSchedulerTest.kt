// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSchedulerTest {

    @Test
    fun `Alarmkette beruecksichtigt Countdown und Listen Widgets`() {
        assertFalse(WidgetScheduler.hasWidgets(intArrayOf(), intArrayOf()))
        assertTrue(WidgetScheduler.hasWidgets(intArrayOf(1), intArrayOf()))
        assertTrue(WidgetScheduler.hasWidgets(intArrayOf(), intArrayOf(2)))
        assertTrue(WidgetScheduler.hasWidgets(intArrayOf(1), intArrayOf(2)))
    }
}
