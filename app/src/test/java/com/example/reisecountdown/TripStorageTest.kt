// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripStorageTest {

    private val trip1 = Trip(1, "Mallorca 2027", 1_800_000_000_000, hasImage = true, notifyDaysBefore = 2)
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
