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
            .setText("England (nf-england)")

        activity.findViewById<Button>(R.id.btn_save).performClick()

        assertEquals("nf-england", TripStorage.getTrips(context).single().countryCode)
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
