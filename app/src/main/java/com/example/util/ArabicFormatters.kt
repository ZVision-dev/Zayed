package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object ArabicFormatters {
    private val arabicMonths = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر",
    )

    private val numberFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    private val wholeNumberFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun currentDayKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun formatMonthLabel(yearMonth: String): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0].toIntOrNull() ?: return yearMonth
        val monthIndex = (parts[1].toIntOrNull() ?: 1) - 1
        val monthName = arabicMonths.getOrElse(monthIndex.coerceIn(0, 11)) { "" }
        return "$monthName $year"
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return currentYearMonth()
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return currentYearMonth()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
        )
    }

    fun remainingDaysInMonth(yearMonth: String): Int {
        val currentYm = currentYearMonth()
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return 1
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (yearMonth != currentYm) return maxDay
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }

    fun formatCurrency(amount: Double, currency: String = "ر.س"): String {
        val absFormatted = if (amount % 1.0 == 0.0) {
            wholeNumberFormat.format(kotlin.math.abs(amount))
        } else {
            numberFormat.format(kotlin.math.abs(amount))
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$absFormatted $currency"
    }

    fun formatCompactAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            wholeNumberFormat.format(amount)
        } else {
            numberFormat.format(amount)
        }
    }

    fun formatTimeArabic(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, period)
    }

    fun formatDayMonthArabic(dayKey: String): String {
        val parts = dayKey.split("-")
        if (parts.size != 3) return dayKey
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val day = parts[2].toIntOrNull() ?: 1
        val monthName = arabicMonths.getOrElse(monthIdx.coerceIn(0, 11)) { "" }
        return "$day $monthName"
    }

    fun roundToTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
