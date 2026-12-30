// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import org.json.JSONArray
import org.json.JSONObject

/** Strenge Validierung für extern ausgewählte JSON-Importe. */
internal object TripImport {
    const val MAX_TRIPS = 500

    fun parse(json: String, maxTrips: Int = MAX_TRIPS): List<Trip> {
        val array = try {
            JSONArray(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("Import ist kein gültiges JSON-Array", e)
        }
        if (array.length() > maxTrips) {
            throw IllegalArgumentException("Maximal $maxTrips Reisen pro Import")
        }

        val trips = mutableListOf<Trip>()
        val ids = mutableSetOf<Long>()
        for (index in 0 until array.length()) {
            val obj = array.optJSONObject(index) ?: throw error(index, "ist kein Objekt")
            val id = longValue(obj, "id", index)
            if (id <= 0L) throw error(index, "id muss positiv sein")
            if (!ids.add(id)) throw error(index, "doppelte id $id")

            val name = stringValue(obj, "name", index)
            val departure = longValue(obj, "departure_millis", index)
            if (departure <= 0L) throw error(index, "departure_millis muss positiv sein")
            val hasImage = booleanValue(obj, "has_image", index)
            val returnMillis = longValue(obj, "return_millis", index, 0L)
            if (returnMillis < 0L || (returnMillis > 0L && returnMillis <= departure)) {
                throw error(index, "return_millis muss nach departure_millis liegen")
            }
            val notify = longValue(obj, "notify_days_before", index, Trip.NOTIFY_OFF.toLong())
            if (notify < -1L || notify > Int.MAX_VALUE) {
                throw error(index, "notify_days_before ist außerhalb des gültigen Bereichs")
            }
            val countryCode = stringValue(obj, "country_code", index, "")
            trips += Trip(
                id,
                name,
                departure,
                hasImage,
                returnMillis,
                notify.toInt(),
                countryCode
            )
        }
        return trips
    }

    private fun longValue(obj: JSONObject, key: String, index: Int, default: Long? = null): Long {
        val value = obj.opt(key) ?: if (default != null) return default else throw error(index, "$key fehlt")
        val number = value as? Number ?: throw error(index, "$key muss eine Zahl sein")
        val result = number.toLong()
        if (number.toDouble() != result.toDouble()) {
            throw error(index, "$key muss eine ganze Zahl sein")
        }
        return result
    }

    private fun stringValue(obj: JSONObject, key: String, index: Int, default: String? = null): String {
        val value = obj.opt(key) ?: if (default != null) return default else throw error(index, "$key fehlt")
        return value as? String ?: throw error(index, "$key muss Text sein")
    }

    private fun booleanValue(obj: JSONObject, key: String, index: Int): Boolean {
        val value = obj.opt(key) ?: return false
        return value as? Boolean ?: throw error(index, "$key muss ein Boolean sein")
    }

    private fun error(index: Int, message: String): IllegalArgumentException =
        IllegalArgumentException("Eintrag ${index + 1}: $message")
}
