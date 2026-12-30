// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import java.util.Locale

/** Gemeinsame Textformate für Countdown-Widget, Listenstatus und Erinnerungen. */
internal object CountdownFormatter {
    fun countdown(
        context: Context,
        remaining: Countdown.Remaining,
        compact: Boolean = false
    ): String {
        if (remaining.days < 1L) {
            return context.getString(
                R.string.widget_countdown_hm_format,
                remaining.hours,
                remaining.minutes
            )
        }
        val daysText = days(context, remaining.days)
        return if (compact) {
            context.getString(R.string.widget_countdown_days_format, daysText)
        } else {
            context.getString(
                R.string.widget_countdown_format,
                daysText,
                remaining.hours,
                remaining.minutes
            )
        }
    }

    fun onSite(context: Context, remaining: Countdown.Remaining): String {
        val value = if (remaining.days < 1L) {
            String.format(Locale.GERMANY, "%02d:%02d", remaining.hours, remaining.minutes)
        } else {
            days(context, remaining.days)
        }
        return context.getString(R.string.widget_on_site_format, value)
    }

    private fun days(context: Context, days: Long): String =
        context.resources.getQuantityString(R.plurals.days, days.toInt(), days)
}
