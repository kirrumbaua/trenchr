package sh.kakarot.trenchr.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object Formatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val comma2 = DecimalFormat("#,##0.00", usSymbols)
    private val comma0 = DecimalFormat("#,##0", usSymbols)

    private val subscriptDigits = charArrayOf(
        '\u2080', '\u2081', '\u2082', '\u2083', '\u2084',
        '\u2085', '\u2086', '\u2087', '\u2088', '\u2089',
    )

    private fun toSubscript(n: Int): String =
        n.toString().map { ch ->
            val d = ch - '0'
            if (d in 0..9) subscriptDigits[d] else ch
        }.joinToString("")

    /**
     * Formats token USD prices preserving exact significant digits for micro-cap Solana tokens
     * using clean subscript notation (e.g. $0.0₅1843) like OKX, Axiom, and Phantom.
     */
    fun formatPriceUsd(price: Double): String {
        if (!price.isFinite() || price <= 0.0) return "$0.00"
        return when {
            price >= 1_000.0 -> "$${comma2.format(price)}"
            price >= 1.0 -> String.format(Locale.US, "$%.2f", price)
            price >= 0.01 -> String.format(Locale.US, "$%.4f", price)
            price >= 0.0001 -> String.format(Locale.US, "$%.6f", price)
            else -> {
                val exp = floor(log10(price)).toInt()
                val leadingZeros = (-exp) - 1
                val scaled = price * 10.0.pow(-exp.toDouble())
                val digits = String.format(Locale.US, "%.3f", scaled).replace(".", "").take(4)
                "$0.0${toSubscript(leadingZeros)}$digits"
            }
        }
    }

    fun formatCompactUsd(value: Double?): String {
        if (value == null || !value.isFinite()) return "--"
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        return when {
            absVal >= 1_000_000_000.0 -> String.format(Locale.US, "%s$%.2fB", sign, absVal / 1_000_000_000.0)
            absVal >= 1_000_000.0 -> String.format(Locale.US, "%s$%.2fM", sign, absVal / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(Locale.US, "%s$%.1fK", sign, absVal / 1_000.0)
            else -> String.format(Locale.US, "%s$%.0f", sign, absVal)
        }
    }

    fun formatSignedCompactUsd(value: Double?): String {
        if (value == null || !value.isFinite()) return "--"
        val sign = if (value > 0) "+" else if (value < 0) "-" else ""
        val absVal = abs(value)
        return when {
            absVal >= 1_000_000_000.0 -> String.format(Locale.US, "%s$%.2fB", sign, absVal / 1_000_000_000.0)
            absVal >= 1_000_000.0 -> String.format(Locale.US, "%s$%.2fM", sign, absVal / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(Locale.US, "%s$%.1fK", sign, absVal / 1_000.0)
            else -> String.format(Locale.US, "%s$%.2f", sign, absVal)
        }
    }

    fun formatPortfolioUsd(value: Double): String {
        if (!value.isFinite()) return "$0.00"
        return "$${comma2.format(value)}"
    }

    fun formatSignedPercent(value: Double?): String {
        if (value == null || !value.isFinite()) return "--"
        val sign = if (value > 0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, value)
    }

    fun formatCount(value: Int?): String {
        if (value == null) return "--"
        return when {
            value >= 1_000_000 -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
            value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            else -> comma0.format(value)
        }
    }

    fun formatTokenAmount(amount: Double): String {
        if (!amount.isFinite() || amount <= 0.0) return "0"
        return when {
            amount >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", amount / 1_000_000_000.0)
            amount >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", amount / 1_000_000.0)
            amount >= 1_000.0 -> String.format(Locale.US, "%.1fK", amount / 1_000.0)
            amount >= 1.0 -> String.format(Locale.US, "%.2f", amount)
            else -> String.format(Locale.US, "%.4f", amount)
        }
    }

    fun formatSwapOutput(rawBaseUnits: String, decimals: Int): String {
        val raw = rawBaseUnits.toDoubleOrNull() ?: return "0"
        if (raw <= 0.0) return "0"
        val ui = raw / 10.0.pow(decimals.coerceIn(0, 12).toDouble())
        return formatTokenAmount(ui)
    }

    fun shortAddress(addr: String): String {
        if (addr.length <= 10) return addr
        return "${addr.take(4)}...${addr.takeLast(4)}"
    }

    fun formatPoolAge(hours: Double?): String {
        if (hours == null || !hours.isFinite() || hours < 0.0) return "--"
        return when {
            hours < 1.0 -> "<1h"
            hours < 48.0 -> "${hours.toInt()}h"
            else -> "${(hours / 24.0).toInt()}d"
        }
    }

    fun formatEntryMultiple(multiple: Double?): String {
        if (multiple == null || !multiple.isFinite() || multiple <= 0.0) return "--"
        return if (multiple < 1.0) {
            String.format(Locale.US, "%.2fx (below winners)", multiple)
        } else {
            String.format(Locale.US, "%.1fx above winners", multiple)
        }
    }
}
