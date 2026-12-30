// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.core.graphics.scale
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
     * 08.05.2099 18:00 Uhr, Erinnerung 3 Tage vorher. Hintergrundbild =
     * mitgeliefertes Demo-Bild (`res/raw/demo_mallorca.jpg`); Ländercode und
     * Flaggen-Fallback = Spanien (`es`), Reiseziel Mallorca.
     */
    const val DEMO_TRIP_ID = 1L

    /** Legt die Demo-Reise einmalig beim Erststart ohne Bestands- oder Legacy-Daten an. */
    fun ensureDemoTrip(context: Context) {
        val p = prefs(context)
        if (p.getBoolean(KEY_DEMO_SEEDED, false)) return
        p.edit { putBoolean(KEY_DEMO_SEEDED, true) }
        if (p.getString(KEY_TRIPS, null) != null || p.getLong(KEY_DEPARTURE, 0L) > 0L) {
            return
        }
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
            countryCode = "es" // Spanien (Reiseziel Mallorca)
        )
        val target = backgroundFile(context, DEMO_TRIP_ID)
        if (!target.exists()) {
            context.resources.openRawResource(R.raw.demo_mallorca).use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        }
        saveTrips(context, listOf(demo))
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Hintergrundbild einer bestimmten Reise. */
    fun backgroundFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.jpg")

    internal fun pendingBackgroundFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.pending.jpg")

    internal fun pendingBackgroundTempFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.pending.tmp")

    internal fun deletedBackgroundFile(context: Context, tripId: Long): File =
        File(context.filesDir, "trip_bg_$tripId.deleted.jpg")

    /** Verschiebt eine Datei nach Möglichkeit atomar und ersetzt das Ziel. */
    internal fun moveReplacing(source: File, target: File): Boolean {
        if (!source.exists()) return false
        return try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
            true
        } catch (_: AtomicMoveNotSupportedException) {
            try {
                Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /** Übernimmt ein staged Bild erst beim Speichern der Reise. */
    internal fun commitPendingBackground(context: Context, tripId: Long): Boolean {
        val pending = pendingBackgroundFile(context, tripId)
        if (!pending.exists()) return true
        return moveReplacing(pending, backgroundFile(context, tripId))
    }

    /** Verschiebt das Bild einer gelöschten Reise in ein Backup für Undo. */
    internal fun backupBackground(context: Context, tripId: Long): File? {
        val target = backgroundFile(context, tripId)
        val backup = deletedBackgroundFile(context, tripId)
        if (!target.exists()) {
            backup.delete()
            return null
        }
        return if (moveReplacing(target, backup)) backup else null
    }

    /** Stellt ein Delete-Backup wieder her; ohne Backup gibt es nichts zu tun. */
    internal fun restoreBackground(context: Context, tripId: Long, backup: File?): Boolean {
        if (backup == null || !backup.exists()) return true
        return moveReplacing(backup, backgroundFile(context, tripId))
    }

    /** Räumt nach einem Prozessneustart nur Temp- und verwaiste Delete-Dateien auf. */
    internal fun cleanupTemporaryBackgrounds(context: Context) {
        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".pending.tmp") || file.name.endsWith(".deleted.jpg")) {
                file.delete()
            }
        }
    }

    /**
     * Hintergrund-Bitmap einer Reise auf höchstens [maxSize] Pixel pro Kante.
     * Eigenes Foto hat Vorrang, sonst die Länderflagge, sonst null.
     */
    fun loadBackground(context: Context, trip: Trip, maxSize: Int): Bitmap? {
        if (maxSize <= 0) return null
        if (trip.hasImage) {
            val file = backgroundFile(context, trip.id)
            if (file.exists()) {
                decodeScaledFile(file, maxSize)?.let { return it }
            }
        }
        if (trip.countryCode.isNotBlank()) {
            val code = trip.countryCode.lowercase()
            return runCatching {
                // PNG ist der mitgelieferte Standard; jpg/gif bleiben als Fallback toleriert.
                for (ext in listOf("png", "jpg", "gif")) {
                    runCatching {
                        context.assets.open("flags/$code.$ext").use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    }.getOrNull()?.let { scaleBitmap(it, maxSize) }?.let { return it }
                }
                null
            }.getOrNull()
        }
        return null
    }

    /** Dekodiert eine Datei erst mit Bounds/SampleSize und skaliert sie anschließend. */
    internal fun decodeScaledFile(file: File, maxSize: Int): Bitmap? {
        if (maxSize <= 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSize)
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return scaleBitmap(bitmap, maxSize)
    }

    /** Zweierpotenz-SampleSize, damit bereits die Dekodierung klein bleibt. */
    internal fun sampleSize(width: Int, height: Int, maxSize: Int): Int {
        if (width <= 0 || height <= 0 || maxSize <= 0) return 1
        var sample = 1
        while (width / sample > maxSize || height / sample > maxSize) {
            sample *= 2
        }
        return sample
    }

    private fun scaleBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSize) return bitmap
        val scale = largest.toFloat() / maxSize
        val scaled = bitmap.scale(
            (bitmap.width / scale).toInt().coerceAtLeast(1),
            (bitmap.height / scale).toInt().coerceAtLeast(1)
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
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
