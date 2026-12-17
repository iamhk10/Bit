package com.iamhk.bit.util

import com.iamhk.bit.data.Prefs
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object Fmt {
    fun grouped(v: Double, decimals: Int = 2): String {
        val neg = v < 0
        val abs = kotlin.math.abs(v)
        val s = String.format(Locale.US, "%.${decimals}f", abs)
        val parts = s.split('.')
        val intPart = parts[0]
        val frac = if (parts.size > 1) parts[1] else ""
        val g = if (Prefs.indianGrouping && intPart.length > 3) {
            val last3 = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            rest.reversed().chunked(2).joinToString(",").reversed() + "," + last3
        } else {
            intPart.reversed().chunked(3).joinToString(",").reversed()
        }
        val body = if (decimals > 0) "$g.$frac" else g
        return if (neg && abs >= 0.005) "-$body" else body
    }

    /** "9,261.00 INR" */
    fun money(v: Double): String = grouped(v) + " " + Prefs.currency

    /** "-120.06k" */
    fun compact(v: Double): String {
        val a = kotlin.math.abs(v)
        val sign = if (v < 0) "-" else ""
        return when {
            a >= 1_000_000_000 -> sign + String.format(Locale.US, "%.2fB", a / 1_000_000_000)
            a >= 1_000_000 -> sign + String.format(Locale.US, "%.2fM", a / 1_000_000)
            a >= 100_000 -> sign + String.format(Locale.US, "%.2fk", a / 1_000)
            else -> grouped(v)
        }
    }

    /** Plain editable number: 1250.5 -> "1250.5", 100.0 -> "100" */
    fun plain(v: Double): String {
        val s = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
        return if (s.isEmpty() || s == "-") "0" else s
    }
}

object Tm {
    val zone: ZoneId get() = ZoneId.systemDefault()

    fun now(): Long = System.currentTimeMillis()
    fun ldt(ms: Long): LocalDateTime = Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime()
    fun date(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun ms(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()
    fun ms(d: LocalDateTime): Long = d.atZone(zone).toInstant().toEpochMilli()
    fun dayStart(ms: Long): Long = ms(date(ms))
    fun today(): LocalDate = LocalDate.now(zone)
    fun monthStart(ym: YearMonth): Long = ms(ym.atDay(1))
    fun monthEnd(ym: YearMonth): Long = ms(ym.plusMonths(1).atDay(1))

    fun monthName(m: Int): String = java.time.Month.of(m).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    fun monthShort(m: Int): String = java.time.Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    fun dayName(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    /** "December 15." */
    fun dayTitle(d: LocalDate): String = monthName(d.monthValue) + " " + d.dayOfMonth + "."

    /** "Today", "Yesterday", "Sunday" (+year when old) */
    fun daySub(d: LocalDate): String {
        val t = today()
        return when {
            d == t -> "Today"
            d == t.minusDays(1) -> "Yesterday"
            d == t.plusDays(1) -> "Tomorrow"
            d.year != t.year -> dayName(d) + ", " + d.year
            else -> dayName(d)
        }
    }

    fun full(ms: Long): String {
        val d = ldt(ms)
        return monthShort(d.monthValue) + " " + d.dayOfMonth + (if (d.year != today().year) ", ${d.year}" else "") +
            " " + String.format(Locale.US, "%02d:%02d", d.hour, d.minute)
    }

    fun dateOnly(ms: Long): String {
        val d = date(ms)
        return monthShort(d.monthValue) + " " + d.dayOfMonth + ", " + d.year
    }
}
