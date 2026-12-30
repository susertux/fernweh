// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.content.edit

/** Interner, nicht exportierter Einstieg für Widget-Bearbeitungen. */
class TripOpenActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearPendingTripId(this)
        val tripId = intent.getLongExtra(MainActivity.EXTRA_TRIP_ID, 0L)
        if (tripId != 0L && TripStorage.getTrips(this).any { it.id == tripId }) {
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putLong(KEY_PENDING_TRIP_ID, tripId)
            }
        }
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
        finish()
    }

    companion object {
        private const val PREFS_NAME = "trip_open"
        private const val KEY_PENDING_TRIP_ID = "pending_trip_id"

        internal fun consumePendingTripId(context: Context): Long {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val tripId = prefs.getLong(KEY_PENDING_TRIP_ID, 0L)
            if (tripId != 0L) prefs.edit { remove(KEY_PENDING_TRIP_ID) }
            return tripId
        }

        private fun clearPendingTripId(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                remove(KEY_PENDING_TRIP_ID)
            }
        }
    }
}
