// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
package com.example.reisecountdown

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Home-Screen-Widget: zeigt Reiseziel, Countdown (Tage + HH:MM) und
 * Abflugzeitpunkt an, mit dem gewählten Foto als Hintergrund.
 */
class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        // Groessen-Aenderung: Widget sofort in passender Variante neu rendern.
        updateWidgets(context, intArrayOf(appWidgetId))
    }

    override fun onEnabled(context: Context) {
        WidgetScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        WidgetScheduler.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, CountdownWidgetProvider::class.java)
                )
                updateWidgets(context, ids)
                if (ids.isNotEmpty()) {
                    WidgetScheduler.scheduleNext(context)
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                WidgetScheduler.scheduleNext(context)
                TripNotifications.reschedule(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        const val ACTION_TICK = "com.example.reisecountdown.ACTION_TICK"

        // Maximale Kantenlänge des Widget-Bitmaps (Binder-Transaktionslimit).
        private const val MAX_WIDGET_IMAGE = 480

        // Dekodieren/Rendern nicht auf dem Main-Thread (Receiver läuft dort).
        private val ioExecutor = Executors.newSingleThreadExecutor()

        // Kleine Widgets (minWidth unterhalb dieser dp) zeigen nur den Tages-Countdown.
        private const val COMPACT_MAX_WIDTH_DP = 200

        private fun isCompact(options: Bundle?): Boolean {
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
            return minWidthDp in 1..COMPACT_MAX_WIDTH_DP
        }

        private fun applyCompactVisibility(views: RemoteViews, compact: Boolean) {
            val nameAndDate = if (compact) View.GONE else View.VISIBLE
            views.setViewVisibility(R.id.widget_trip_name, nameAndDate)
            views.setViewVisibility(R.id.widget_date, nameAndDate)
            views.setViewVisibility(R.id.widget_bg, if (compact) View.GONE else View.VISIBLE)
        }

        fun updateWidgets(context: Context, appWidgetIds: IntArray?) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = appWidgetIds ?: manager.getAppWidgetIds(
                ComponentName(appContext, CountdownWidgetProvider::class.java)
            )
            ioExecutor.execute {
                for (id in ids) {
                    updateWidget(appContext, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)

            val trip = TripStorage.getNextTrip(context)
            val name = trip?.name?.ifBlank { context.getString(R.string.default_trip) }
                ?: context.getString(R.string.default_trip)
            val departure = trip?.departureMillis ?: 0L
            val now = System.currentTimeMillis()

            // Kleine Widgets zeigen nur den Countdown (Tage), ohne Bild.
            val compact = isCompact(manager.getAppWidgetOptions(appWidgetId))
            applyCompactVisibility(views, compact)

            if (departure <= 0L) {
                views.setTextViewText(R.id.widget_trip_name, context.getString(R.string.widget_no_trip))
                views.setTextViewText(R.id.widget_countdown, context.getString(R.string.widget_tap_to_setup))
                views.setTextViewText(R.id.widget_date, "")
            } else if (departure <= now) {
                views.setTextViewText(R.id.widget_trip_name, name)
                views.setTextViewText(R.id.widget_countdown, context.getString(R.string.widget_go))
                views.setTextViewText(
                    R.id.widget_date,
                    context.getString(R.string.widget_departure, formatDateTime(departure))
                )
            } else {
                val remaining = Countdown.remaining(departure, now)
                val daysText = context.resources.getQuantityString(
                    R.plurals.days, remaining.days.toInt(), remaining.days
                )
                views.setTextViewText(R.id.widget_trip_name, name)
                views.setTextViewText(
                    R.id.widget_countdown,
                    if (compact) context.getString(R.string.widget_countdown_days_format, daysText)
                    else context.getString(
                        R.string.widget_countdown_format, daysText, remaining.hours, remaining.minutes
                    )
                )
                views.setTextViewText(
                    R.id.widget_date,
                    context.getString(R.string.widget_departure, formatDateTime(departure))
                )
            }

            val imageFile = trip?.takeIf { it.hasImage }?.let { TripStorage.backgroundFile(context, it.id) }
            val bitmap = if (imageFile != null && imageFile.exists()) {
                decodeScaled(imageFile, MAX_WIDGET_IMAGE)
            } else {
                null
            }
            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_bg, bitmap)
            } else {
                views.setImageViewResource(R.id.widget_bg, R.drawable.widget_bg_default)
            }

            val openApp = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openApp,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun formatDateTime(millis: Long): String =
            SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY).format(millis)

        private fun decodeScaled(file: File, maxSize: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeFile(file.absolutePath, options)
        }
    }
}
