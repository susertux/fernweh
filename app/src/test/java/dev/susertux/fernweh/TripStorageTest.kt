// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripStorageTest {

    private val trip1 = Trip(1, "Mallorca 2027", 1_800_000_000_000, hasImage = true, returnMillis = 1_810_000_000_000, notifyDaysBefore = 2, countryCode = "es")
    private val trip2 = Trip(2, "Städtereise", 1_700_000_000_000, hasImage = false, notifyDaysBefore = Trip.NOTIFY_OFF)

    @Test
    fun `JSON-Roundtrip erhaelt alle Felder`() {
        val json = TripStorage.toJson(listOf(trip1, trip2))
        val restored = TripStorage.fromJson(json)
        assertEquals(listOf(trip1, trip2), restored)
    }

    @Test
    fun `JSON ohne notify_days_before liest NOTIFY_OFF`() {
        // Format vor v1.3: ohne Erinnerungs-Feld
        val legacyJson = """[{"id":7,"name":"Alt","departure_millis":123456789,"has_image":true}]"""
        val restored = TripStorage.fromJson(legacyJson)
        assertEquals(listOf(Trip(7, "Alt", 123456789, hasImage = true, notifyDaysBefore = Trip.NOTIFY_OFF)), restored)
    }

    @Test
    fun `JSON ohne country_code liest leer`() {
        // Format vor Flaggen-Feature: ohne country_code
        val legacyJson = """[{"id":7,"name":"Alt","departure_millis":123456789,"has_image":false,"return_millis":0,"notify_days_before":-1}]"""
        val restored = TripStorage.fromJson(legacyJson)
        assertEquals("", restored[0].countryCode)
    }

    @Test
    fun `JSON exportiert country_code immer`() {
        val json = TripStorage.toJson(listOf(trip1, trip2))
        assertTrue(json.contains("\"country_code\":\"es\""))
        assertTrue(json.contains("\"country_code\":\"\""))
    }

    @Test
    fun `JSON ohne return_millis liest 0`() {
        // Format vor Rueckflug-Feature: ohne return_millis
        val legacyJson = """[{"id":7,"name":"Alt","departure_millis":123456789,"has_image":false,"notify_days_before":-1}]"""
        val restored = TripStorage.fromJson(legacyJson)
        assertEquals(0L, restored[0].returnMillis)
    }

    @Test
    fun `pickTripForWidget nimmt zugeordnete Reise`() {
        val now = 1_750_000_000_000
        // trip2 ist eigentlich die nächste, aber trip1 ist fest zugeordnet
        val picked = TripStorage.pickTripForWidget(listOf(trip2, trip1), preferredId = 1L, now)
        assertEquals(trip1, picked)
    }

    @Test
    fun `pickTripForWidget faellt auf naechste zurueck wenn Zuordnung fehlt`() {
        val now = 1_750_000_000_000
        val picked = TripStorage.pickTripForWidget(listOf(trip2, trip1), preferredId = 999L, now)
        assertEquals(trip1, picked)
    }

    @Test
    fun `pickTripForWidget mit 0 waehlt automatisch die naechste`() {
        val now = 1_750_000_000_000
        val picked = TripStorage.pickTripForWidget(listOf(trip2, trip1), preferredId = 0L, now)
        assertEquals(trip1, picked)
    }

    @Test
    fun `pickTripForWidget mit leerer Liste gibt null`() {
        assertNull(TripStorage.pickTripForWidget(emptyList(), preferredId = 1L, now = 0L))
    }

    @Test
    fun `leere Liste ergibt leeres JSON-Array`() {
        assertTrue(TripStorage.fromJson(TripStorage.toJson(emptyList())).isEmpty())
    }

    @Test
    fun `pickNextTrip waehlt kleinsten Abflug in der Zukunft`() {
        val now = 1_750_000_000_000
        val next = TripStorage.pickNextTrip(listOf(trip2, trip1), now)
        assertEquals(trip1, next)
    }

    @Test
    fun `pickNextTrip ohne Zukunft waehlt zuletzt vergangene`() {
        val now = 1_900_000_000_000
        val next = TripStorage.pickNextTrip(listOf(trip2, trip1), now)
        assertEquals(trip1, next)
    }

    @Test
    fun `pickNextTrip mit leerer Liste gibt null`() {
        assertNull(TripStorage.pickNextTrip(emptyList(), 0L))
    }
}
