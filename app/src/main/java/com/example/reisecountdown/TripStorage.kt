// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/** Eine Reise: ID, Name, Abflugzeitpunkt (Millisekunden), ob ein eigenes Bild gesetzt ist. */
data class Trip(
    val id: Long,
    val name: String,
    val departureMillis: Long,
    val hasImage: Boolean = false,
    /** Optionaler Rückflug (Millisekunden); 0 = nicht gesetzt. */
    val returnMillis: Long = 0L,
    /** Erinnerung: Tage vor Abflug ([NOTIFY_OFF] = aus, 0 = am Abflugtag). */
    val notifyDaysBefore: Int = Trip.NOTIFY_OFF,
    /** ISO-3166 alpha-2 Ländercode ("" = keins); Flagge als Hintergrund-Fallback. */
    val countryCode: String = ""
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
    private const val KEY_DEMO_SEEDED = "demo_seeded"

    /**
     * Demo-Reise, die beim ersten Start automatisch angelegt wird:
     * Mallorca 2099, Abflug 01.05.2099 07:00 Uhr (lokal), Rückflug
     * 08.05.2099 18:00 Uhr, Erinnerung 3 Tage vorher, Hintergrundbild =
     * Mallorca-Flagge (Public Domain, aus den App-Ressourcen
     * `res/raw/demo_mallorca.jpg` kopiert).
     */
    const val DEMO_TRIP_ID = 1L

    /** Legt die Demo-Reise einmalig an (Flag zuerst gesetzt — getTrips() ruft diese Funktion auf). */
    fun ensureDemoTrip(context: Context) {
        val p = prefs(context)
        if (p.getBoolean(KEY_DEMO_SEEDED, false)) return
        p.edit { putBoolean(KEY_DEMO_SEEDED, true) }
        val departure = Calendar.getInstance().apply {
            set(2099, Calendar.MAY, 1, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val returnTrip = Calendar.getInstance().apply {
            set(2099, Calendar.MAY, 8, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val demo = Trip(
            DEMO_TRIP_ID, "Mallorca 2099", departure,
            hasImage = true,
            returnMillis = returnTrip,
            notifyDaysBefore = 3,
            countryCode = "es-ib" // Balearische Inseln (Mallorca)
        )
        val target = backgroundFile(context, DEMO_TRIP_ID)
        if (!target.exists()) {
            context.resources.openRawResource(R.raw.demo_mallorca).use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        }
        val existing = p.getString(KEY_TRIPS, null)?.let { fromJson(it) } ?: emptyList()
        saveTrips(context, listOf(demo) + existing.filterNot { it.id == DEMO_TRIP_ID })
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Hintergrundbild einer bestimmten Reise. */
    fun backgroundFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.jpg")

    /**
     * Hintergrund-Bitmap einer Reise: eigenes Foto (Datei) hat Vorrang, sonst
     * die Länderflagge aus `assets/flags/<code>.png`, sonst null (Default im Layout).
     */
    fun loadBackground(context: Context, trip: Trip): android.graphics.Bitmap? {
        if (trip.hasImage) {
            val f = backgroundFile(context, trip.id)
            if (f.exists()) {
                android.graphics.BitmapFactory.decodeFile(f.absolutePath)?.let { return it }
            }
        }
        if (trip.countryCode.isNotBlank()) {
            val code = trip.countryCode.lowercase()
            return runCatching {
                // .png zuerst, dann .jpg/.gif (einige Regionsflaggen als JPEG)
                for (ext in listOf("png", "jpg", "gif")) {
                    runCatching {
                        context.assets.open("flags/$code.$ext").use { input ->
                            android.graphics.BitmapFactory.decodeStream(input)
                        }
                    }.getOrNull()?.let { return it }
                }
                null
            }.getOrNull()
        }
        return null
    }

    fun getTrips(context: Context): List<Trip> {
        ensureDemoTrip(context)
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
                    .put("return_millis", t.returnMillis)
                    .put("notify_days_before", t.notifyDaysBefore)
                    .put("country_code", t.countryCode)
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
                o.optLong("return_millis", 0L),
                o.optInt("notify_days_before", Trip.NOTIFY_OFF),
                o.optString("country_code", "")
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
        clearWidgetMappingsForTrip(context, id)
    }

    // --- Widget-Zuordnung: welche Reise ein bestimmtes Widget zeigt -----------

    private const val WIDGET_PREFS = "widget_settings"

    private fun widgetPrefs(context: Context) =
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)

    /** Merkt, welche Reise ein Widget fest anzeigen soll (0 = automatisch die nächste). */
    fun setWidgetTrip(context: Context, widgetId: Int, tripId: Long) {
        widgetPrefs(context).edit { putLong("trip_$widgetId", tripId) }
    }

    /** 0, wenn das Widget automatisch die nächste Reise zeigt. */
    fun getWidgetTripId(context: Context, widgetId: Int): Long =
        widgetPrefs(context).getLong("trip_$widgetId", 0L)

    fun clearWidgetTrip(context: Context, widgetId: Int) {
        widgetPrefs(context).edit { remove("trip_$widgetId") }
    }

    /** Entfernt alle Widget-Zuordnungen auf eine gelöschte Reise. */
    fun clearWidgetMappingsForTrip(context: Context, tripId: Long) {
        val p = widgetPrefs(context)
        val keys = p.all.filter { it.value == tripId }.keys
        if (keys.isNotEmpty()) {
            p.edit { keys.forEach { remove(it) } }
        }
    }

    /**
     * Reise für ein Widget: die fest zugeordnete, falls sie noch existiert,
     * sonst die nächste anstehende (reine Logik, testbar ohne Android-Laufzeit).
     */
    internal fun pickTripForWidget(trips: List<Trip>, preferredId: Long, now: Long): Trip? {
        if (preferredId != 0L) {
            trips.firstOrNull { it.id == preferredId }?.let { return it }
        }
        return pickNextTrip(trips, now)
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
