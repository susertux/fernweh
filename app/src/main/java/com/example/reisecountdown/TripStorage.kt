// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Eine Reise: eindeutige ID, Name und Abflugzeitpunkt (Millisekunden). */
data class Trip(val id: Long, val name: String, val departureMillis: Long)

/**
 * Persistiert die Reiseliste als JSON in SharedPreferences und das
 * Hintergrundbild im internen Speicher. Migriert automatisch das alte
 * Einzel-Reise-Format (Keys trip_name/departure_millis).
 */
object TripStorage {
    private const val PREFS_NAME = "reise_countdown"
    private const val KEY_TRIPS = "trips_json"
    private const val KEY_HAS_IMAGE = "has_image"
    private const val KEY_TRIP_NAME = "trip_name"
    private const val KEY_DEPARTURE = "departure_millis"

    const val BG_FILE_NAME = "trip_bg.jpg"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getTrips(context: Context): List<Trip> {
        val p = prefs(context)
        val json = p.getString(KEY_TRIPS, null)
        if (json != null) {
            val arr = JSONArray(json)
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Trip(o.getLong("id"), o.getString("name"), o.getLong("departure_millis"))
            }
        }
        // Migration: alte Einzel-Reise übernehmen
        val oldDep = p.getLong(KEY_DEPARTURE, 0L)
        if (oldDep > 0L) {
            val migrated = listOf(
                Trip(System.currentTimeMillis(), p.getString(KEY_TRIP_NAME, "") ?: "", oldDep)
            )
            saveTrips(context, migrated)
            p.edit().remove(KEY_TRIP_NAME).remove(KEY_DEPARTURE).apply()
            return migrated
        }
        return emptyList()
    }

    fun saveTrips(context: Context, trips: List<Trip>) {
        val arr = JSONArray()
        for (t in trips) {
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("departure_millis", t.departureMillis)
            )
        }
        prefs(context).edit().putString(KEY_TRIPS, arr.toString()).apply()
    }

    fun addOrUpdateTrip(context: Context, trip: Trip) {
        val trips = getTrips(context).toMutableList()
        val idx = trips.indexOfFirst { it.id == trip.id }
        if (idx >= 0) trips[idx] = trip else trips.add(trip)
        saveTrips(context, trips)
    }

    fun deleteTrip(context: Context, id: Long) {
        saveTrips(context, getTrips(context).filterNot { it.id == id })
    }

    /**
     * Nächste anstehende Reise (kleinster Abflug in der Zukunft). Falls keine
     * mehr ansteht, die zuletzt vergangene (für den „Los geht's!“-Zustand).
     */
    fun getNextTrip(context: Context): Trip? {
        val now = System.currentTimeMillis()
        val trips = getTrips(context)
        return trips.filter { it.departureMillis > now }.minByOrNull { it.departureMillis }
            ?: trips.maxByOrNull { it.departureMillis }
    }

    fun setHasImage(context: Context, has: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAS_IMAGE, has).apply()
    }

    fun hasImage(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAS_IMAGE, false)

    fun backgroundFile(context: Context): File = File(context.filesDir, BG_FILE_NAME)
}
