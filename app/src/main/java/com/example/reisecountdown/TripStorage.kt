// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Eine Reise: ID, Name, Abflugzeitpunkt (Millisekunden), ob ein eigenes Bild gesetzt ist. */
data class Trip(
    val id: Long,
    val name: String,
    val departureMillis: Long,
    val hasImage: Boolean = false,
    /** Erinnerung: Tage vor Abflug ([NOTIFY_OFF] = aus, 0 = am Abflugtag). */
    val notifyDaysBefore: Int = Trip.NOTIFY_OFF
) {
    companion object {
        const val NOTIFY_OFF = -1
    }
}

/**
 * Persistiert die Reiseliste als JSON in SharedPreferences. Jedes Reise hat
 * optional ein eigenes Hintergrundbild als JPEG im internen Speicher
 * (`files/trip_bg_<id>.jpg`). Migriert das alte Einzel-Reise-Format inkl.
 * globalem Bild automatisch.
 */
object TripStorage {
    private const val PREFS_NAME = "reise_countdown"
    private const val KEY_TRIPS = "trips_json"
    // Legacy-Keys (Einzel-Reise-Format vor v1.2)
    private const val KEY_TRIP_NAME = "trip_name"
    private const val KEY_DEPARTURE = "departure_millis"
    private const val KEY_HAS_IMAGE = "has_image"
    private const val LEGACY_BG_FILE = "trip_bg.jpg"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Hintergrundbild einer bestimmten Reise. */
    fun backgroundFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.jpg")

    fun getTrips(context: Context): List<Trip> {
        val p = prefs(context)
        val json = p.getString(KEY_TRIPS, null)
        if (json != null) {
            return fromJson(json)
        }
        // Migration: alte Einzel-Reise + globales Hintergrundbild uebernehmen
        val oldDep = p.getLong(KEY_DEPARTURE, 0L)
        if (oldDep > 0L) {
            val id = System.currentTimeMillis()
            val legacyBg = File(context.filesDir, LEGACY_BG_FILE)
            val hasImg = p.getBoolean(KEY_HAS_IMAGE, false) && legacyBg.exists()
            if (hasImg) {
                legacyBg.copyTo(backgroundFile(context, id), overwrite = true)
                legacyBg.delete()
            }
            val migrated = listOf(Trip(id, p.getString(KEY_TRIP_NAME, "") ?: "", oldDep, hasImg))
            saveTrips(context, migrated)
            p.edit {
                remove(KEY_TRIP_NAME)
                remove(KEY_DEPARTURE)
                remove(KEY_HAS_IMAGE)
            }
            return migrated
        }
        return emptyList()
    }

    fun saveTrips(context: Context, trips: List<Trip>) {
        prefs(context).edit { putString(KEY_TRIPS, toJson(trips)) }
    }

    /** Serialisiert die Reiseliste (reine Logik, testbar ohne Android-Laufzeit). */
    internal fun toJson(trips: List<Trip>): String {
        val arr = JSONArray()
        for (t in trips) {
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("departure_millis", t.departureMillis)
                    .put("has_image", t.hasImage)
                    .put("notify_days_before", t.notifyDaysBefore)
            )
        }
        return arr.toString()
    }

    /** Deserialisiert die Reiseliste (reine Logik, testbar ohne Android-Laufzeit). */
    internal fun fromJson(json: String): List<Trip> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Trip(
                o.getLong("id"),
                o.getString("name"),
                o.getLong("departure_millis"),
                o.optBoolean("has_image", false),
                o.optInt("notify_days_before", Trip.NOTIFY_OFF)
            )
        }
    }

    fun addOrUpdateTrip(context: Context, trip: Trip) {
        val trips = getTrips(context).toMutableList()
        val idx = trips.indexOfFirst { it.id == trip.id }
        if (idx >= 0) trips[idx] = trip else trips.add(trip)
        saveTrips(context, trips)
    }

    fun deleteTrip(context: Context, id: Long) {
        saveTrips(context, getTrips(context).filterNot { it.id == id })
        backgroundFile(context, id).delete()
    }

    /**
     * Nächste anstehende Reise (kleinster Abflug in der Zukunft). Falls keine
     * mehr ansteht, die zuletzt vergangene (für den „Los geht's!“-Zustand).
     */
    fun getNextTrip(context: Context): Trip? = pickNextTrip(getTrips(context), System.currentTimeMillis())

    /** Auswahl der nächsten Reise (reine Logik, testbar ohne Android-Laufzeit). */
    internal fun pickNextTrip(trips: List<Trip>, now: Long): Trip? {
        return trips.filter { it.departureMillis > now }.minByOrNull { it.departureMillis }
            ?: trips.maxByOrNull { it.departureMillis }
    }
}
