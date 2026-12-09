package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")
    private val MONTHS_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val MONTHS_LONG = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val DAYS_LONG = arrayOf(
        "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    )

    private val FRACTION_REGEX = Regex("\\.\\d+")
    private val TZ_COLON_REGEX = Regex("([+-]\\d{2}):(\\d{2})$")

    private val SDF_SHORT_TIMESTAMP = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM HH:mm", ID_LOCALE)
    }
    private val SDF_FULL_TIMESTAMP = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", ID_LOCALE)
    }
    private val SDF_END_OF_DAY = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    }
    private val SDF_ISO_TZ = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
    }
    private val SDF_ISO_UTC = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    private val SDF_ISO_DATE = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return buildString(10) {
            append(y).append('-')
            if (m < 10) append('0')
            append(m).append('-')
            if (d < 10) append('0')
            append(d)
        }
    }

    fun dayAndMonth(isoDate: String): Pair<String, String> {
        if (isoDate.length < 10 || isoDate[4] != '-' || isoDate[7] != '-') {
            val parts = isoDate.take(10).split("-")
            if (parts.size != 3) return "-" to "-"
            val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            return day to MONTHS_SHORT.getOrElse(monthIdx) { "-" }
        }
        val monthNum = parseTwoDigits(isoDate, 5) ?: return "-" to "-"
        val dayNum = parseTwoDigits(isoDate, 8)
        val dayStr = dayNum?.toString() ?: isoDate.substring(8, 10)
        val month = MONTHS_SHORT.getOrElse(monthNum - 1) { "-" }
        return dayStr to month
    }

    private fun parseTwoDigits(s: String, offset: Int): Int? {
        val c1 = s[offset] - '0'
        val c2 = s[offset + 1] - '0'
        return if (c1 in 0..9 && c2 in 0..9) c1 * 10 + c2 else null
    }

    fun formatShortDate(isoDate: String): String {
        val (d, m) = dayAndMonth(isoDate)
        return "$d $m"
    }

    fun formatFullToday(): String {
        val cal = Calendar.getInstance()
        val dayName = DAYS_LONG.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = MONTHS_LONG.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return "$dayName, $dayNum $monthName $year"
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return "-"
        return SDF_SHORT_TIMESTAMP.get()?.format(Date(ms)) ?: "-"
    }

    fun formatFullTimestamp(ms: Long): String {
        if (ms <= 0L) return "-"
        return SDF_FULL_TIMESTAMP.get()?.format(Date(ms)) ?: "-"
    }

    fun endOfDayMillis(isoDate: String): Long {
        if (isoDate.length < 10) return Long.MAX_VALUE
        return runCatching {
            SDF_END_OF_DAY.get()?.parse("${isoDate.take(10)} 23:59:59")?.time ?: Long.MAX_VALUE
        }.getOrDefault(Long.MAX_VALUE)
    }

    fun parseIsoMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val raw = iso.trim()
        if (raw.length == 10 && raw[4] == '-' && raw[7] == '-') {
            return runCatching { SDF_ISO_DATE.get()?.parse(raw)?.time ?: 0L }.getOrDefault(0L)
        }
        val cleaned = raw
            .replace(' ', 'T')
            .let { if ('.' in it) FRACTION_REGEX.replace(it, "") else it }
            .let { if (it.endsWith('Z')) it.dropLast(1) + "+0000" else TZ_COLON_REGEX.replace(it, "$1$2") }

        val formatter = when {
            cleaned.length >= 20 && (cleaned.endsWith("+0000") || cleaned.length == 24) -> SDF_ISO_TZ.get()
            'T' in cleaned -> SDF_ISO_UTC.get()
            else -> SDF_ISO_DATE.get()
        }
        val primary = runCatching { formatter?.parse(cleaned)?.time }.getOrNull()
        if (primary != null) return primary

        // Fallback across all patterns if timestamp had an unexpected offset/shape
        for (tl in arrayOf(SDF_ISO_TZ, SDF_ISO_UTC, SDF_ISO_DATE)) {
            val res = runCatching { tl.get()?.parse(cleaned)?.time }.getOrNull()
            if (res != null) return res
        }
        return 0L
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
