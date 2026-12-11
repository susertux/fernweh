// SPDX-License-Identifier: MIT
package com.example.reisecountdown

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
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

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            TripStorage.clearWidgetTrip(context, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, CountdownWidgetProvider::class.java)
                )
                updateWidgets(context, ids)
                TripListWidgetProvider.updateAll(context)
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
        const val ACTION_TICK = "dev.susertux.fernweh.ACTION_TICK"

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

            val now = System.currentTimeMillis()
            // Fest zugeordnete Reise dieses Widgets, sonst die nächste anstehende.
            val trip = TripStorage.pickTripForWidget(
                TripStorage.getTrips(context),
                TripStorage.getWidgetTripId(context, appWidgetId),
                now
            )
            val name = trip?.name?.ifBlank { context.getString(R.string.default_trip) }
                ?: context.getString(R.string.default_trip)
            val departure = trip?.departureMillis ?: 0L

            // Kleine Widgets zeigen nur den Countdown (Tage), ohne Bild.
            val options = manager.getAppWidgetOptions(appWidgetId)
            val compact = isCompact(options)
            applyCompactVisibility(views, compact)

            // Flache Widgets bekommen kleinere Schrift.
            val maxHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
            val small = maxHeightDp in 1..139
            views.setTextViewTextSize(R.id.widget_countdown, TypedValue.COMPLEX_UNIT_SP, if (small) 20f else 28f)
            views.setTextViewTextSize(R.id.widget_trip_name, TypedValue.COMPLEX_UNIT_SP, if (small) 13f else 15f)
            views.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, if (small) 11f else 12f)

            // Abgerundete Ecken ab API 31 (Outline kommt vom Hintergrund-Drawable).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
                views.setBoolean(R.id.widget_root, "setClipToOutline", true)
                views.setBoolean(R.id.widget_bg, "setClipToOutline", true)
            }

            if (departure <= 0L) {
                views.setTextViewText(R.id.widget_trip_name, context.getString(R.string.widget_no_trip))
                views.setTextViewText(R.id.widget_countdown, context.getString(R.string.widget_tap_to_setup))
                views.setTextViewText(R.id.widget_date, "")
            } else {
                // Optionaler Rückflug: vor Ort Countdown bis Rückflug, danach Count-Up.
                val returnTrip = trip?.returnMillis?.takeIf { it > departure }
                when {
                    now < departure -> {
                        views.setTextViewText(R.id.widget_trip_name, name)
                        views.setTextViewText(
                            R.id.widget_countdown,
                            countdownText(context, Countdown.remaining(departure, now), compact)
                        )
                        views.setTextViewText(
                            R.id.widget_date,
                            context.getString(R.string.widget_departure, formatDateTime(departure))
                        )
                    }
                    returnTrip != null && now < returnTrip -> {
                        views.setTextViewText(R.id.widget_trip_name, name)
                        views.setTextViewText(
                            R.id.widget_countdown,
                            countdownText(context, Countdown.remaining(returnTrip, now), compact)
                        )
                        views.setTextViewText(
                            R.id.widget_date,
                            context.getString(R.string.widget_return, formatDateTime(returnTrip))
                        )
                    }
                    else -> {
                        // Reise läuft (bzw. ist vorbei): Count-Up seit Abflug/Rückflug.
                        val start = returnTrip ?: departure
                        val since = Countdown.remaining(now, start)
                        val dateLabel = if (returnTrip != null) R.string.widget_return
                            else R.string.widget_departure
                        val sinceLabel = if (returnTrip != null) R.string.widget_since_back
                            else R.string.widget_since_trip
                        views.setTextViewText(R.id.widget_trip_name, name)
                        if (since.days < 1L) {
                            views.setTextViewText(R.id.widget_countdown, context.getString(R.string.widget_go))
                        } else {
                            val sinceText = context.resources.getQuantityString(
                                R.plurals.days_since, since.days.toInt(), since.days
                            )
                            views.setTextViewText(
                                R.id.widget_countdown,
                                context.getString(sinceLabel, sinceText)
                            )
                        }
                        views.setTextViewText(
                            R.id.widget_date,
                            context.getString(dateLabel, formatDateTime(start))
                        )
                    }
                }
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
            // Tap auf den Reiseziel-Namen öffnet direkt die Bearbeitung dieser Reise.
            val editTrip = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_TRIP_ID, trip?.id ?: 0L),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_trip_name, editTrip)

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun countdownText(
            context: Context,
            remaining: Countdown.Remaining,
            compact: Boolean
        ): String {
            val daysText = context.resources.getQuantityString(
                R.plurals.days, remaining.days.toInt(), remaining.days
            )
            return if (compact) {
                context.getString(R.string.widget_countdown_days_format, daysText)
            } else {
                context.getString(
                    R.string.widget_countdown_format,
                    daysText, remaining.hours, remaining.minutes
                )
            }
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
