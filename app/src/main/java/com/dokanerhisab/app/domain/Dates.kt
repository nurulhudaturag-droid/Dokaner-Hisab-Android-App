package com.dokanerhisab.app.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Business dates are plain "yyyy-MM-dd" strings interpreted as Asia/Dhaka calendar days.
 * Uses SimpleDateFormat + TimeZone (not java.time) to stay compatible with minSdk 24 without desugaring.
 */
object Dates {

    private val DHAKA: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    private val BN_MONTHS = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private fun fmt(pattern: String): SimpleDateFormat =
        SimpleDateFormat(pattern, Locale.US).apply { timeZone = DHAKA }

    /** Today's date in Dhaka as yyyy-MM-dd. */
    fun today(): String = fmt("yyyy-MM-dd").format(Date())

    fun isValidDate(s: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(s)) return false
        return try {
            val df = fmt("yyyy-MM-dd")
            df.isLenient = false
            val parsed: Date = df.parse(s) ?: return false
            // round-trip check
            fmt("yyyy-MM-dd").format(parsed) == s
        } catch (e: Exception) {
            false
        }
    }

    /** Calendar day-of-week, 0=Sunday .. 6=Saturday. */
    fun dayOfWeek(iso: String): Int {
        val c = toCalendar(iso) ?: return 0
        return c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // SUNDARY=1 -> 0
    }

    /** "১০ ডিসেম্বর, ২০২৬" style. */
    fun formatBn(iso: String): String {
        val c = toCalendar(iso) ?: return iso
        val day = c.get(Calendar.DAY_OF_MONTH)
        val month = BN_MONTHS[c.get(Calendar.MONTH)]
        val year = c.get(Calendar.YEAR)
        return Bangla.toBn("$day $month, $year")
    }

    /** "১০/১২/২৬" compact style for charts/rows. */
    fun formatShort(iso: String): String {
        val c = toCalendar(iso) ?: return iso
        val d = c.get(Calendar.DAY_OF_MONTH)
        val m = c.get(Calendar.MONTH) + 1
        val y = c.get(Calendar.YEAR) % 100
        return Bangla.toBn("$d/%m/$y")
    }

    fun addDays(iso: String, days: Int): String {
        val c = toCalendar(iso) ?: return iso
        c.add(Calendar.DAY_OF_MONTH, days)
        return fmt("yyyy-MM-dd").format(c.time)
    }

    /** This week's Saturday-start date for the given date. */
    fun weekStart(iso: String = today()): String {
        val dow = dayOfWeek(iso) // 0=Sun..6=Sat
        val diffFromSat = (dow - 6 + 7) % 7
        return addDays(iso, -diffFromSat)
    }

    fun monthStart(iso: String): String = iso.take(7) + "-01"

    /** Previous calendar month as (start, end). */
    fun lastMonthRange(): Pair<String, String> {
        val thisStart = monthStart(today())
        val prevEnd = addDays(thisStart, -1)
        return monthStart(prevEnd) to prevEnd
    }

    private fun toCalendar(iso: String): Calendar? {
        return try {
            val df = fmt("yyyy-MM-dd")
            df.isLenient = false
            val d = df.parse(iso) ?: return null
            Calendar.getInstance(DHAKA, Locale.US).apply { time = d }
        } catch (e: Exception) {
            null
        }
    }
}