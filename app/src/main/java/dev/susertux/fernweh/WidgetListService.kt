// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/**
 * RemoteViewsService für das Listen-Widget: eine Zeile pro Reise mit
 * kompaktem Status („Noch X Tage · HH:MM“, „Noch X Tage vor Ort“, „Seit X Tagen
 * unterwegs/zurück“). Tippen auf eine Zeile öffnet die App direkt in der
 * Bearbeitung dieser Reise ([MainActivity.EXTRA_TRIP_ID]).
 */
class WidgetListService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        Factory(applicationContext)

    private class Factory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
        private var trips: List<Trip> = emptyList()

        override fun onCreate() {}

        override fun onDataSetChanged() {
            trips = TripStorage.getTrips(context).sortedBy { it.departureMillis }
        }

        override fun onDestroy() {}

        override fun getCount(): Int = trips.size

        override fun getViewAt(position: Int): RemoteViews =
            buildItemViews(context, trips[position])

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewTypeCount(): Int = 1

        override fun getItemId(position: Int): Long = trips[position].id

        override fun hasStableIds(): Boolean = true
    }

    companion object {
        /** Eine Listen-Zeile — wird vom Service (API < 31) und vom Provider (API 31+) genutzt. */
        fun buildItemViews(context: Context, trip: Trip): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_list_item)
            views.setTextViewText(
                R.id.widget_item_name,
                trip.name.ifBlank { context.getString(R.string.default_trip) }
            )
            views.setTextViewText(
                R.id.widget_item_status,
                WidgetStatus.line(context, trip, System.currentTimeMillis())
            )
            val fillIn = Intent()
                .setAction(Intent.ACTION_VIEW)
                .setData(android.net.Uri.parse("fernweh://widget/trip/${trip.id}"))
                .putExtra(MainActivity.EXTRA_TRIP_ID, trip.id)
            views.setOnClickFillInIntent(R.id.widget_list_item_root, fillIn)
            return views
        }
    }
}
