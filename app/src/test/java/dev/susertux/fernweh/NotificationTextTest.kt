// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationTextTest {
    private lateinit var context: Application

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        TripNotifications.cancel(context)
        listOf("reise_countdown", "trip_notifications").forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit { clear() }
        }
        notificationManager().cancelAll()
    }

    @Test
    fun `Notification enthaelt nur ein Noch`() {
        val now = System.currentTimeMillis()
        val trip = Trip(
            id = 91,
            name = "Textreise",
            departureMillis = now + 2 * TripNotifications.DAY_MILLIS,
            notifyDaysBefore = 2
        )
        TripStorage.saveTrips(context, listOf(trip))
        val intent = Intent(context, TripNotificationReceiver::class.java)
            .setAction(TripNotifications.ACTION_FIRE)
            .putExtra(TripNotifications.EXTRA_TRIP_ID, trip.id)

        TripNotificationReceiver().onReceive(context, intent)

        val notification = shadowOf(notificationManager()).getNotification(
            TripNotifications.notificationTag(trip.id),
            TripNotifications.NOTIFICATION_ID
        )
        assertNotNull(notification)
        val text = notification.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertEquals(1, Regex("noch", RegexOption.IGNORE_CASE).findAll(text).count())
    }

    private fun notificationManager(): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
