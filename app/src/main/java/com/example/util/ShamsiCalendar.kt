package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object ShamsiCalendar {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val persianGroupingSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = '٬'
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                '٫' -> sb.append('.')
                ',', '٬', ' ' -> {}
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun stripNumericSeparators(raw: String): String =
        buildString(raw.length) {
            for (ch in raw) {
                if (ch != ',' && ch != '٬' && ch != ' ') append(ch)
            }
        }

    fun parseDoubleOrNull(raw: String): Double? {
        val cleaned = toLatinDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun parseIntOrNull(raw: String): Int? {
        val cleaned = toLatinDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toIntOrNull()
    }

    fun parseAmount(raw: String): Double = parseDoubleOrNull(raw) ?: 0.0

    fun formatRial(amount: Double, suffix: String = " ریال"): String {
        val df = DecimalFormat("#,###", persianGroupingSymbols)
        val absStr = df.format(kotlin.math.round(abs(amount)).toLong())
        val sign = if (amount < 0) "-" else ""
        return toPersianDigits("$sign$absStr$suffix")
    }

    fun formatPlainNumber(value: Double): String {
        val df = DecimalFormat("#,###", persianGroupingSymbols)
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        val sign = if (rounded < 0) "-" else ""
        val absVal = abs(rounded)
        val longVal = absVal.toLong()
        val str = if (absVal == longVal.toDouble()) {
            sign + df.format(longVal)
        } else {
            val raw = String.format(Locale.US, "%.2f", absVal).trimEnd('0').trimEnd('.')
            val dotIdx = raw.indexOf('.')
            if (dotIdx >= 0) {
                val intDigits = raw.substring(0, dotIdx).toLongOrNull() ?: 0L
                val fracPart = raw.substring(dotIdx)
                sign + df.format(intDigits) + fracPart
            } else {
                sign + df.format(longVal)
            }
        }
        return toPersianDigits(str)
    }

    fun todayShamsi(): String {
        val cal = Calendar.getInstance()
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
    }

    fun nowTimeStr(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun epochToTimeStr(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return toPersianDigits(
            String.format(
                Locale.US,
                "%02d:%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                cal.get(Calendar.SECOND)
            )
        )
    }

    fun currentShamsiYear(): Int = todayShamsi().take(4).toIntOrNull() ?: 1404

    fun isLeapJalali(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = ((n + 1) % 33 - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInJalaliMonth(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        else -> if (isLeapJalali(jy)) 30 else 29
    }

    fun addMonthsShamsi(dateStr: String, months: Int): String {
        val parts = toLatinDigits(dateStr).split("/")
        if (parts.size != 3) return dateStr
        var y = parts[0].toIntOrNull() ?: return dateStr
        var m = (parts[1].toIntOrNull() ?: return dateStr) + months
        var d = parts[2].toIntOrNull() ?: return dateStr
        while (m > 12) {
            m -= 12
            y += 1
        }
        while (m < 1) {
            m += 12
            y -= 1
        }
        val maxD = daysInJalaliMonth(y, m)
        if (d > maxD) d = maxD
        return String.format(Locale.US, "%04d/%02d/%02d", y, m, d)
    }

    fun addDaysShamsi(dateStr: String, days: Int): String {
        val cal = jalaliToCalendar(dateStr) ?: return dateStr
        cal.add(Calendar.DAY_OF_MONTH, days)
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
    }

    fun daysBetweenShamsi(fromShamsi: String, toShamsi: String): Int {
        val c1 = jalaliToCalendar(fromShamsi) ?: return 0
        val c2 = jalaliToCalendar(toShamsi) ?: return 0
        val diffMs = c2.timeInMillis - c1.timeInMillis
        return (diffMs / 86_400_000L).toInt()
    }

    fun jalaliToCalendar(dateStr: String): Calendar? {
        val parts = toLatinDigits(dateStr).split("/")
        if (parts.size != 3) return null
        val jy = parts[0].toIntOrNull() ?: return null
        val jm = parts[1].toIntOrNull() ?: return null
        val jd = parts[2].toIntOrNull() ?: return null
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        return Calendar.getInstance().apply {
            set(gy, gm - 1, gd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return Triple(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy2 = jy + 1595
        var days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30 + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun numberToPersianWords(nInput: Long): String {
        if (nInput == 0L) return "صفر"
        if (nInput < 0L) return "منفی ${numberToPersianWords(-nInput)}"
        val yek = arrayOf("", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه")
        val dah = arrayOf("ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده")
        val dahgan = arrayOf("", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود")
        val sadgan = arrayOf("", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد")
        val scale = arrayOf("", "هزار", "میلیون", "میلیارد", "تریلیون")

        fun threeDigits(num: Int): String {
            val parts = mutableListOf<String>()
            val s = num / 100
            val rem = num % 100
            if (s > 0) parts += sadgan[s]
            if (rem in 10..19) {
                parts += dah[rem - 10]
            } else {
                val d = rem / 10
                val y = rem % 10
                if (d > 1) parts += dahgan[d]
                if (y > 0) parts += yek[y]
            }
            return parts.joinToString(" و ")
        }

        var rem = nInput
        var idx = 0
        val chunks = mutableListOf<String>()
        while (rem > 0 && idx < scale.size) {
            val part = (rem % 1000).toInt()
            if (part > 0) {
                val word = threeDigits(part)
                chunks += if (scale[idx].isNotEmpty()) "$word ${scale[idx]}" else word
            }
            rem /= 1000
            idx++
        }
        return chunks.reversed().joinToString(" و ")
    }
}
