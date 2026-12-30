// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityStateTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        listOf("reise_countdown", "trip_open").forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit { clear() }
        }
        TripStorage.saveTrips(context, emptyList())
    }

    @Test
    fun `Formular und Pickerzustand ueberstehen Recreation`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.findViewById<Button>(R.id.btn_new_trip).performClick()

        val departure = 1_900_000_000_000L
        val returning = departure + 86_400_000L
        setField(activity, "departureMillis", departure)
        setField(activity, "returnMillis", returning)
        setField(activity, "editingTripId", 42L)
        setField(activity, "pendingImageTripId", 42L)
        setField(activity, "selectedCountryCode", "de")
        activity.findViewById<EditText>(R.id.input_name).setText("Islandrundreise")
        activity.findViewById<AutoCompleteTextView>(R.id.spinner_country).setText("Deutschland")
        activity.findViewById<Spinner>(R.id.spinner_notify).setSelection(4)

        controller.recreate()
        val recreated = controller.get()

        assertEquals(View.VISIBLE, recreated.findViewById<View>(R.id.form_container).visibility)
        assertEquals(View.GONE, recreated.findViewById<View>(R.id.btn_new_trip).visibility)
        assertEquals("Islandrundreise", recreated.findViewById<EditText>(R.id.input_name).text.toString())
        assertEquals("Deutschland", recreated.findViewById<AutoCompleteTextView>(R.id.spinner_country).text.toString())
        assertEquals(4, recreated.findViewById<Spinner>(R.id.spinner_notify).selectedItemPosition)
        assertEquals(departure, getField<Long>(recreated, "departureMillis"))
        assertEquals(returning, getField<Long>(recreated, "returnMillis"))
        assertEquals(42L, getField<Long?>(recreated, "editingTripId"))
        assertEquals(42L, getField<Long?>(recreated, "pendingImageTripId"))
        assertEquals("de", getField<String>(recreated, "selectedCountryCode"))
        assertEquals(true, getField<Boolean>(recreated, "countryTextDirty"))

        val format = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY)
        assertEquals(format.format(departure), recreated.findViewById<TextView>(R.id.text_datetime).text.toString())
        assertEquals(format.format(returning), recreated.findViewById<TextView>(R.id.text_return).text.toString())
    }

    @Test
    fun `Eindeutiger Laendername speichert den zugehoerigen Code`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<Button>(R.id.btn_new_trip).performClick()
        setField(activity, "departureMillis", 1_900_000_000_000L)
        activity.findViewById<EditText>(R.id.input_name).setText("Englandreise")
        activity.findViewById<AutoCompleteTextView>(R.id.spinner_country)
            .setText("England (gb-eng)")

        activity.findViewById<Button>(R.id.btn_save).performClick()

        assertEquals("gb-eng", TripStorage.getTrips(context).single().countryCode)
    }

    @Test
    fun `Legacy Code bleibt beim Bearbeiten erhalten und Kein Land leert ihn`() {
        val legacy = Trip(
            id = 77L,
            name = "Legacy Reise",
            departureMillis = 1_900_000_000_000L,
            countryCode = "es-ib"
        )
        TripStorage.saveTrips(context, listOf(legacy))
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val startEdit = MainActivity::class.java.getDeclaredMethod("startEdit", Trip::class.java)
        val saveTrip = MainActivity::class.java.getDeclaredMethod("saveTrip")
        startEdit.isAccessible = true
        saveTrip.isAccessible = true

        startEdit.invoke(activity, legacy)
        saveTrip.invoke(activity)

        assertEquals("es-ib", TripStorage.getTrips(context).single().countryCode)

        startEdit.invoke(activity, TripStorage.getTrips(context).single())
        activity.findViewById<AutoCompleteTextView>(R.id.spinner_country).setText("Kein Land")
        saveTrip.invoke(activity)

        assertEquals("", TripStorage.getTrips(context).single().countryCode)
    }

    @Test
    fun `Country Dirty State uebersteht Recreation`() {
        val legacy = Trip(
            id = 78L,
            name = "Legacy Recreation",
            departureMillis = 1_900_000_000_000L,
            countryCode = "es-ib"
        )
        val startEdit = MainActivity::class.java.getDeclaredMethod("startEdit", Trip::class.java)
        val saveTrip = MainActivity::class.java.getDeclaredMethod("saveTrip")
        startEdit.isAccessible = true
        saveTrip.isAccessible = true

        fun saveAfterRecreate(
            expectedDirty: Boolean,
            changeText: (AutoCompleteTextView) -> Unit
        ): String {
            TripStorage.saveTrips(context, listOf(legacy))
            val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            startEdit.invoke(controller.get(), legacy)
            val country = controller.get().findViewById<AutoCompleteTextView>(R.id.spinner_country)
            changeText(country)
            controller.recreate()
            assertEquals(expectedDirty, getField<Boolean>(controller.get(), "countryTextDirty"))
            saveTrip.invoke(controller.get())
            return TripStorage.getTrips(context).single().countryCode
        }

        assertEquals("es-ib", saveAfterRecreate(false) { _ -> })
        assertEquals("", saveAfterRecreate(true) { it.setText("Kein Land") })
        assertEquals("de", saveAfterRecreate(true) { it.setText("Deutschland") })
    }

    @Test
    fun `Fokuswechsel ueberschreibt manuellen Laendertext nicht`() {
        val legacy = Trip(
            id = 79L,
            name = "Legacy Fokus",
            departureMillis = 1_900_000_000_000L,
            countryCode = "es-ib"
        )
        val startEdit = MainActivity::class.java.getDeclaredMethod("startEdit", Trip::class.java)
        val saveTrip = MainActivity::class.java.getDeclaredMethod("saveTrip")
        startEdit.isAccessible = true
        saveTrip.isAccessible = true

        fun saveWithFocusChange(text: String): String {
            TripStorage.saveTrips(context, listOf(legacy))
            val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
            startEdit.invoke(activity, legacy)
            val country = activity.findViewById<AutoCompleteTextView>(R.id.spinner_country)
            assertEquals(true, country.requestFocus())
            country.setText(text)
            country.clearFocus()

            assertEquals(text, country.text.toString())
            assertEquals(true, getField<Boolean>(activity, "countryTextDirty"))
            saveTrip.invoke(activity)
            return TripStorage.getTrips(context).single().countryCode
        }

        assertEquals("de", saveWithFocusChange("Deutschland"))
        assertEquals("", saveWithFocusChange("Kein Land"))
    }

    private fun setField(activity: MainActivity, name: String, value: Any?) {
        val field = MainActivity::class.java.getDeclaredField(name)
        field.isAccessible = true
        field.set(activity, value)
    }

    private fun <T> getField(activity: MainActivity, name: String): T {
        val field = MainActivity::class.java.getDeclaredField(name)
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return field.get(activity) as T
    }
}
