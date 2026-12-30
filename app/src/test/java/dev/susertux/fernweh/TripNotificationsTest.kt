// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripNotificationsTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        TripNotifications.cancel(context)
        listOf("reise_countdown", "trip_notifications").forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit { clear() }
        }
    }

    @Test
    fun `Abflugtag gilt am gesamten Kalendertag`() {
        val now = 1_800_000_000_000L
        val trip = Trip(1, "Abflug", now, notifyDaysBefore = 0)

        assertEquals(now, TripNotifications.triggerAt(trip))
        assertTrue(TripNotifications.shouldNotify(trip, now))
        assertTrue(TripNotifications.shouldNotify(trip, now + 1))
        assertFalse(TripNotifications.shouldNotify(trip, now + TripNotifications.DAY_MILLIS))
    }

    @Test
    fun `Frueher Alarm und ausgeschaltete Erinnerung werden nicht gepostet`() {
        val now = 1_800_000_000_000L
        val departure = now + TripNotifications.DAY_MILLIS
        val trip = Trip(2, "Später", departure, notifyDaysBefore = 0)

        assertFalse(TripNotifications.shouldNotify(trip, now))
        assertTrue(TripNotifications.shouldNotify(trip, departure))
        assertFalse(TripNotifications.shouldNotify(trip.copy(notifyDaysBefore = Trip.NOTIFY_OFF), departure))
    }

    @Test
    fun `Snooze nur mit aktiver Erinnerung in der Zukunft und vor Abflug`() {
        val now = 1_800_000_000_000L
        val trip = Trip(3, "Snooze", now + 2 * TripNotifications.DAY_MILLIS, notifyDaysBefore = 1)

        assertTrue(TripNotifications.snoozeAllowed(trip, now + TripNotifications.DAY_MILLIS, now))
        assertFalse(TripNotifications.snoozeAllowed(trip, now + 2 * TripNotifications.DAY_MILLIS, now))
        assertFalse(TripNotifications.snoozeAllowed(trip, now, now))
        assertFalse(TripNotifications.snoozeAllowed(null, now + TripNotifications.DAY_MILLIS, now))
        assertFalse(
            TripNotifications.snoozeAllowed(
                trip.copy(notifyDaysBefore = Trip.NOTIFY_OFF),
                now + TripNotifications.DAY_MILLIS,
                now
            )
        )
    }

    @Test
    fun `Gleiche Trigger erhalten eigene Alarme und werden beim Cancel entfernt`() {
        val trigger = System.currentTimeMillis() + 60_000L
        val first = Trip(1, "Erste", trigger, notifyDaysBefore = 0)
        val second = Trip(4_294_967_297L, "Zweite", trigger, notifyDaysBefore = 0)
        TripStorage.saveTrips(context, listOf(first, second))

        TripNotifications.reschedule(context)

        val alarms = shadowOf(alarmManager()).scheduledAlarms
        assertEquals(2, alarms.size)
        val intents = alarms.map { shadowOf(it.operation).savedIntent }
        assertEquals(
            setOf(
                "fernweh://notification/fire/1",
                "fernweh://notification/fire/4294967297"
            ),
            intents.map { it.data.toString() }.toSet()
        )
        assertTrue(intents.all { it.action == TripNotifications.ACTION_FIRE })

        TripStorage.saveTrips(context, listOf(first))
        TripNotifications.reschedule(context)

        val remaining = shadowOf(alarmManager()).scheduledAlarms
        assertEquals(1, remaining.size)
        assertEquals(
            "fernweh://notification/fire/1",
            shadowOf(remaining.single().operation).savedIntent.data.toString()
        )
    }

    @Test
    fun `Snooze Alarm verwendet eigene Action und Daten URI`() {
        val now = System.currentTimeMillis()
        val trip = Trip(7, "Snooze", now + 2 * TripNotifications.DAY_MILLIS, notifyDaysBefore = 1)
        TripStorage.saveTrips(context, listOf(trip))

        TripNotifications.snooze(context, trip.id, now + TripNotifications.DAY_MILLIS)

        val alarms = shadowOf(alarmManager()).scheduledAlarms
        assertEquals(1, alarms.size)
        val intent = shadowOf(alarms.single().operation).savedIntent
        assertEquals(TripNotifications.ACTION_SNOOZE_FIRE, intent.action)
        assertEquals("fernweh://notification/snooze/7", intent.data.toString())
    }

    @Test
    fun `Snooze für unbekannte Reise plant keinen Alarm`() {
        TripNotifications.snooze(context, 999L, System.currentTimeMillis() + TripNotifications.DAY_MILLIS)

        assertTrue(shadowOf(alarmManager()).scheduledAlarms.isEmpty())
    }

    @Test
    fun `Notification Tags bleiben bei langen IDs eindeutig`() {
        assertTrue(TripNotifications.notificationTag(1L) != TripNotifications.notificationTag(4_294_967_297L))
    }

    @Test
    fun `Legacy Alarme ohne Data URI werden beim Cancel entfernt`() {
        val trigger = System.currentTimeMillis() + 60_000L
        scheduleLegacy(TripNotifications.ACTION_FIRE, 8484, trigger)
        scheduleLegacy(TripNotifications.ACTION_SNOOZE, 8485, trigger)
        assertEquals(2, shadowOf(alarmManager()).scheduledAlarms.size)

        TripNotifications.cancel(context)

        assertTrue(shadowOf(alarmManager()).scheduledAlarms.isEmpty())
    }

    private fun scheduleLegacy(action: String, requestCode: Int, triggerAt: Long) {
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(action)
            .putExtra(TripNotifications.EXTRA_TRIP_ID, 1L)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager().setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun alarmManager(): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
}
