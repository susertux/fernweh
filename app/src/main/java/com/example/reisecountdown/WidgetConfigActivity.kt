// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import androidx.activity.ComponentActivity
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Konfigurations-Dialog beim Platzieren eines Widgets: wählt, welche Reise
 * dieses Widget fest anzeigen soll (oder automatisch die nächste). Die Wahl
 * wird pro Widget-ID in den Widget-Prefs gespeichert.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var tripIds = listOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        setContentView(R.layout.activity_widget_config)
        val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY)
        val trips = TripStorage.getTrips(this).sortedBy { it.departureMillis }

        tripIds = listOf(0L) + trips.map { it.id }
        val labels = listOf(getString(R.string.widget_config_auto)) + trips.map {
            val name = it.name.ifBlank { getString(R.string.default_trip) }
            "$name — ${dateTimeFormat.format(it.departureMillis)}"
        }
        val spinner = findViewById<Spinner>(R.id.spinner_trip)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            labels
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // Bisherige Wahl vorbelegen, falls das Widget rekonfiguriert wird.
        val current = TripStorage.getWidgetTripId(this, appWidgetId)
        val idx = tripIds.indexOf(current)
        if (idx >= 0) spinner.setSelection(idx)

        findViewById<Button>(R.id.btn_apply).setOnClickListener {
            val selected = tripIds.getOrElse(spinner.selectedItemPosition) { 0L }
            TripStorage.setWidgetTrip(this, appWidgetId, selected)
            // Widget initial rendern, sonst wird es nach OK nicht übernommen.
            CountdownWidgetProvider.updateWidgets(
                this,
                intArrayOf(appWidgetId)
            )
            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(Activity.RESULT_OK, result)
            finish()
        }
        findViewById<Button>(R.id.btn_cancel_config).setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }
    }
}
