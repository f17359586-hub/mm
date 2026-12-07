package com.shop.accounting.util
import android.icu.text.DateFormat
import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.PersianCalendar
import android.icu.util.ULocale
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

const val DAY = 86_400_000L
private val faLoc = Locale("fa", "IR")
private val persian = ULocale("fa_IR@calendar=persian")

fun Long.money(): String = NumberFormat.getIntegerInstance(faLoc).format(this)
fun Double.qty(): String = if (this % 1.0 == 0.0) toLong().money() else NumberFormat.getInstance(faLoc).format(this)

fun String.latinDigits(): String {
    val sb = StringBuilder()
    for (ch in this) when (ch) {
        in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
        in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
        '٫' -> sb.append('.')
        ',', '٬', '،', ' ' -> {}
        else -> sb.append(ch)
    }
    return sb.toString()
}
fun String.toNum(): Double = latinDigits().toDoubleOrNull() ?: 0.0
fun String.toMoney(): Long = toNum().toLong()

fun fmtDate(ms: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM, persian).format(Date(ms))
fun fmtPattern(ms: Long, p: String): String = SimpleDateFormat(p, persian).format(Date(ms))

fun dayStart(d: LocalDate): Long = d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun todayStart(): Long = dayStart(LocalDate.now())

private fun persianCal(): PersianCalendar = PersianCalendar().also {
    it.set(Calendar.HOUR_OF_DAY, 0); it.set(Calendar.MINUTE, 0); it.set(Calendar.SECOND, 0); it.set(Calendar.MILLISECOND, 0)
}
/** Start of the current Persian (Jalali) month or year. */
fun persianStart(year: Boolean): Long {
    val c = persianCal()
    if (year) c.set(Calendar.DAY_OF_YEAR, 1) else c.set(Calendar.DAY_OF_MONTH, 1)
    return c.timeInMillis
}

data class Bucket(val from: Long, val to: Long, val label: String)

fun buckets(from: Long, to: Long): List<Bucket> {
    val span = to - from
    if (span <= DAY) {
        val step = span / 6
        return (0 until 6).map { Bucket(from + it * step, from + (it + 1) * step, fmtPattern(from + it * step, "HH")) }
    }
    if (span <= 62 * DAY) {
        val out = ArrayList<Bucket>(); var s = from
        while (s < to) { out.add(Bucket(s, minOf(s + DAY, to), fmtPattern(s, "d"))); s += DAY }
        return out
    }
    val out = ArrayList<Bucket>()
    val c = persianCal(); c.timeInMillis = from; c.set(Calendar.DAY_OF_MONTH, 1)
    while (c.timeInMillis < to && out.size < 60) {
        val s = c.timeInMillis; c.add(Calendar.MONTH, 1)
        out.add(Bucket(maxOf(s, from), minOf(c.timeInMillis, to), fmtPattern(s, "MMM")))
    }
    return out
}
