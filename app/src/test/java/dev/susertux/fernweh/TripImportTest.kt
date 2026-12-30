// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TripImportTest {

    @Test
    fun `Gueltiger Import liest alle Felder`() {
        val json = """[{"id":7,"name":"Reise","departure_millis":1800000000000,"has_image":true,"return_millis":1800001000000,"notify_days_before":3,"country_code":"es"}]"""

        val trips = TripImport.parse(json)

        assertEquals(
            listOf(
                Trip(
                    7,
                    "Reise",
                    1_800_000_000_000L,
                    hasImage = true,
                    returnMillis = 1_800_001_000_000L,
                    notifyDaysBefore = 3,
                    countryCode = "es"
                )
            ),
            trips
        )
    }

    @Test
    fun `Fehlende optionale Felder erhalten ihre Defaults`() {
        val json = """[{"id":7,"name":"Reise","departure_millis":1800000000000}]"""

        val trip = TripImport.parse(json).single()

        assertEquals(false, trip.hasImage)
        assertEquals(0L, trip.returnMillis)
        assertEquals(Trip.NOTIFY_OFF, trip.notifyDaysBefore)
        assertEquals("", trip.countryCode)
    }

    @Test
    fun `Doppelte IDs werden abgelehnt`() {
        val json = """[{"id":7,"name":"A","departure_millis":1},{"id":7,"name":"B","departure_millis":2}]"""

        val error = assertThrows(IllegalArgumentException::class.java) { TripImport.parse(json) }

        assertTrue(error.message!!.contains("doppelte id 7"))
    }

    @Test
    fun `Falsche Feldtypen werden abgelehnt`() {
        val json = """[{"id":"7","name":"Reise","departure_millis":1800000000000}]"""

        val error = assertThrows(IllegalArgumentException::class.java) { TripImport.parse(json) }

        assertTrue(error.message!!.contains("id muss eine Zahl sein"))
    }

    @Test
    fun `Rückflug vor oder gleich Abflug wird abgelehnt`() {
        val json = """[{"id":7,"name":"Reise","departure_millis":1800000000000,"return_millis":1800000000000}]"""

        val error = assertThrows(IllegalArgumentException::class.java) { TripImport.parse(json) }

        assertTrue(error.message!!.contains("return_millis"))
    }

    @Test
    fun `Ungueltiger Erinnerungswert wird abgelehnt`() {
        val json = """[{"id":7,"name":"Reise","departure_millis":1800000000000,"notify_days_before":-2}]"""

        val error = assertThrows(IllegalArgumentException::class.java) { TripImport.parse(json) }

        assertTrue(error.message!!.contains("notify_days_before"))
    }

    @Test
    fun `Trip Limit wird durchgesetzt`() {
        val json = """[{"id":7,"name":"Reise","departure_millis":1800000000000}]"""

        val error = assertThrows(IllegalArgumentException::class.java) {
            TripImport.parse(json, maxTrips = 0)
        }

        assertTrue(error.message!!.contains("Maximal 0"))
    }

    @Test
    fun `Nur ein JSON Array ist erlaubt`() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            TripImport.parse("""{"id":7}""")
        }

        assertTrue(error.message!!.contains("JSON-Array"))
    }

    @Test
    fun `Gebrochene IDs werden abgelehnt`() {
        val json = """[{"id":1.5,"name":"Reise","departure_millis":1800000000000}]"""

        val error = assertThrows(IllegalArgumentException::class.java) { TripImport.parse(json) }

        assertTrue(error.message!!.contains("ganze Zahl"))
    }
}
