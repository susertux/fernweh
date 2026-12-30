// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripStorageMigrationTest {
    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        prefs = context.getSharedPreferences("reise_countdown", Context.MODE_PRIVATE)
        prefs.edit { clear() }
        File(context.filesDir, "trip_bg.jpg").delete()
        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("trip_bg_") && file.name.endsWith(".jpg")) file.delete()
        }
    }

    @Test
    fun `vorhandene ID 1 wird nicht durch die Demo ersetzt`() {
        val existing = Trip(1, "Bestandsreise", 1_800_000_000_000, hasImage = true)
        prefs.edit { putString("trips_json", TripStorage.toJson(listOf(existing))) }
        val userImage = TripStorage.backgroundFile(context, existing.id)
        userImage.writeText("user-image")

        val trips = TripStorage.getTrips(context)

        assertEquals(listOf(existing), trips)
        assertEquals("user-image", userImage.readText())
        assertEquals(TripStorage.toJson(listOf(existing)), prefs.getString("trips_json", null))
    }

    @Test
    fun `Legacy Reise wird vor dem Demo Seed migriert`() {
        val departure = 1_800_000_000_000L
        prefs.edit {
            putString("trip_name", "Legacy Reise")
            putLong("departure_millis", departure)
            putBoolean("has_image", true)
        }
        val legacyImage = File(context.filesDir, "trip_bg.jpg")
        legacyImage.writeText("legacy-image")

        val trips = TripStorage.getTrips(context)

        assertEquals(1, trips.size)
        val migrated = trips.single()
        assertEquals("Legacy Reise", migrated.name)
        assertEquals(departure, migrated.departureMillis)
        assertTrue(migrated.hasImage)
        assertTrue(migrated.id != TripStorage.DEMO_TRIP_ID)
        assertFalse(legacyImage.exists())
        assertEquals("legacy-image", TripStorage.backgroundFile(context, migrated.id).readText())
        assertFalse(prefs.contains("trip_name"))
        assertFalse(prefs.contains("departure_millis"))
        assertFalse(prefs.contains("has_image"))
        assertEquals(TripStorage.toJson(trips), prefs.getString("trips_json", null))
    }

    @Test
    fun `vorhandenes JSON hat Vorrang vor Legacy Schluesseln`() {
        val existing = Trip(42, "Aktuelle Reise", 1_800_000_000_000)
        prefs.edit {
            putString("trips_json", TripStorage.toJson(listOf(existing)))
            putString("trip_name", "Alte Reise")
            putLong("departure_millis", 1_700_000_000_000)
        }

        assertEquals(listOf(existing), TripStorage.getTrips(context))
    }

    @Test
    fun `leere vorhandene Liste bleibt leer`() {
        prefs.edit { putString("trips_json", "[]") }

        assertTrue(TripStorage.getTrips(context).isEmpty())
        assertEquals("[]", prefs.getString("trips_json", null))
    }

    @Test
    fun `frischer Start legt genau eine Demo an`() {
        val first = TripStorage.getTrips(context)
        val second = TripStorage.getTrips(context)

        assertEquals(1, first.size)
        assertEquals(TripStorage.DEMO_TRIP_ID, first.single().id)
        assertEquals("Mallorca 2099", first.single().name)
        assertEquals("es", first.single().countryCode)
        assertEquals(first, second)
        assertTrue(TripStorage.backgroundFile(context, TripStorage.DEMO_TRIP_ID).exists())
    }
}
