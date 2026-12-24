package dev.typetype.android.core.ui.util

import android.icu.text.CompactDecimalFormat
import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** The one way the app writes counts, durations and dates, in the language of the device. */
object Formats {
    /** 5,1 M / 579 k / 16 k / 842: one decimal under ten units, none above, never rounded up. */
    fun count(value: Long, locale: Locale = Locale.getDefault()): String {
        val format = CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
        format.roundingMode = BigDecimal.ROUND_DOWN
        format.maximumFractionDigits = 0
        val whole = format.format(value.coerceAtLeast(0L))
        if (value < 1_000L || whole.count(Char::isDigit) > 1) return whole
        format.maximumFractionDigits = 1
        return format.format(value)
    }

    /** 7:44 or 1:02:03. */
    fun duration(seconds: Long): String {
        val total = seconds.coerceAtLeast(0L)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val rest = total % 60
        return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, rest) else "%d:%02d".format(minutes, rest)
    }

    fun durationOfMillis(millis: Long): String = duration(millis / 1000)

    /** Always relative, whatever the age: 4 days ago, 3 months ago, 1 year ago, in 2 hours. */
    fun ago(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val format = RelativeDateTimeFormatter.getInstance(
            ULocale.forLocale(locale),
            null,
            RelativeDateTimeFormatter.Style.LONG,
            DisplayContext.CAPITALIZATION_NONE,
        )
        val seconds = abs(nowMillis - timestampMillis) / 1000
        if (seconds < 60) return format.format(Direction.PLAIN, RelativeDateTimeFormatter.AbsoluteUnit.NOW)
        val (amount, unit) = when {
            seconds < 3_600 -> seconds / 60 to RelativeUnit.MINUTES
            seconds < 86_400 -> seconds / 3_600 to RelativeUnit.HOURS
            seconds < 7 * 86_400 -> seconds / 86_400 to RelativeUnit.DAYS
            seconds < 30 * 86_400 -> seconds / (7 * 86_400) to RelativeUnit.WEEKS
            seconds < 365 * 86_400 -> seconds / (30 * 86_400) to RelativeUnit.MONTHS
            else -> seconds / (365 * 86_400) to RelativeUnit.YEARS
        }
        val direction = if (timestampMillis > nowMillis) Direction.NEXT else Direction.LAST
        return format.format(amount.toDouble(), direction, unit)
    }

    /** 23 déc. 2026, in the order of the language. */
    fun day(millis: Long, locale: Locale = Locale.getDefault()): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(millis))
}
