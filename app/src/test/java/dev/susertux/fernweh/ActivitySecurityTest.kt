// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.EditText
import androidx.core.content.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ActivitySecurityTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        listOf("reise_countdown", "trip_open").forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit { clear() }
        }
    }

    @Test
    fun `Externer Trip Extra öffnet MainActivity nicht im Bearbeitungsmodus`() {
        val trip = Trip(11, "Extern", 1_800_000_000_000)
        TripStorage.saveTrips(context, listOf(trip))
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TRIP_ID, trip.id)

        val activity = Robolectric.buildActivity(MainActivity::class.java, intent).setup().get()

        assertEquals(View.GONE, activity.findViewById<View>(R.id.form_container).visibility)
    }

    @Test
    fun `Interner Dispatcher öffnet genau eine validierte Reise`() {
        val trip = Trip(12, "Intern", 1_800_000_000_000)
        TripStorage.saveTrips(context, listOf(trip))
        val intent = Intent(context, TripOpenActivity::class.java)
            .putExtra(MainActivity.EXTRA_TRIP_ID, trip.id)
        val dispatcher = Robolectric.buildActivity(TripOpenActivity::class.java, intent).setup().get()

        val mainIntent = shadowOf(dispatcher).nextStartedActivity
        assertEquals(MainActivity::class.java.name, mainIntent.component?.className)
        val activity = Robolectric.buildActivity(MainActivity::class.java, mainIntent).setup().get()

        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.form_container).visibility)
        assertEquals("Intern", activity.findViewById<EditText>(R.id.input_name).text.toString())
        assertEquals(0L, TripOpenActivity.consumePendingTripId(context))
    }

    @Test
    fun `Dispatcher mit unbekannter Reise öffnet nur die Übersicht`() {
        val intent = Intent(context, TripOpenActivity::class.java)
            .putExtra(MainActivity.EXTRA_TRIP_ID, 999L)
        val dispatcher = Robolectric.buildActivity(TripOpenActivity::class.java, intent).setup().get()

        assertEquals(0L, TripOpenActivity.consumePendingTripId(context))
        val activity = Robolectric.buildActivity(
            MainActivity::class.java,
            shadowOf(dispatcher).nextStartedActivity
        ).setup().get()
        assertEquals(View.GONE, activity.findViewById<View>(R.id.form_container).visibility)
    }

    @Test
    fun `Widget Config Request validiert Action Aufrufer und Widget ID`() {
        val valid = configIntent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE, 7)

        assertTrue(WidgetConfigActivity.isValidRequest(valid, "launcher", 7, true))
        assertFalse(
            WidgetConfigActivity.isValidRequest(
                configIntent(Intent.ACTION_VIEW, 7),
                "launcher",
                7,
                true
            )
        )
        assertFalse(WidgetConfigActivity.isValidRequest(valid, null, 7, true))
        assertFalse(WidgetConfigActivity.isValidRequest(valid, "", 7, true))
        assertFalse(
            WidgetConfigActivity.isValidRequest(
                valid,
                "launcher",
                AppWidgetManager.INVALID_APPWIDGET_ID,
                true
            )
        )
        assertFalse(WidgetConfigActivity.isValidRequest(valid, "launcher", 7, false))
    }

    @Test
    fun `Widget Config Activity lehnt ungueltigen externen Request ab`() {
        val intent = configIntent(Intent.ACTION_VIEW, 7)

        val activity = Robolectric.buildActivity(WidgetConfigActivity::class.java, intent).setup().get()

        assertTrue(activity.isFinishing)
    }

    private fun configIntent(action: String, appWidgetId: Int): Intent =
        Intent(action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
