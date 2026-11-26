package com.financetrack.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** Formatting helpers. Indian digit grouping, ₹ symbol, always 2 decimals. */
object Fmt {
    private val inLocale = Locale("en", "IN")

    fun money(value: Double, symbol: String = "₹", decimals: Int = 2): String {
        val nf = NumberFormat.getNumberInstance(inLocale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val sign = if (value < 0) "-" else ""
        return "$sign$symbol${nf.format(abs(value))}"
    }

    fun compact(value: Double, symbol: String = "₹"): String {
        val abs = abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            abs >= 10_000_000 -> "$sign$symbol${"%.1f".format(abs / 10_000_000)}Cr"
            abs >= 100_000 -> "$sign$symbol${"%.1f".format(abs / 100_000)}L"
            abs >= 1_000 -> "$sign$symbol${"%.1f".format(abs / 1_000)}k"
            else -> money(value, symbol, if (value % 1.0 == 0.0) 0 else 2)
        }
    }

    fun prettyDate(iso: String): String =
        runCatching { LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMM yyyy")) }.getOrDefault(iso)

    fun shortDate(iso: String): String =
        runCatching { LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrDefault(iso)

    fun monthLabel(ym: YearMonth): String = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    fun monthShort(ym: YearMonth): String = ym.format(DateTimeFormatter.ofPattern("MMM"))

    fun incomeExpenseLabel(amount: Double, isIncome: Boolean, symbol: String = "₹"): String =
        (if (isIncome) "+" else "-") + money(amount, symbol)

    fun percent(v: Double): String = "${"%.0f".format(v)}%"
}
