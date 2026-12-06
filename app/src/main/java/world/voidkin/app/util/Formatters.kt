package world.voidkin.app.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val usdFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }

    fun formatUsdBalance(amount: Double): String {
        return usdFormat.format(amount)
    }

    fun formatTokenPrice(price: Double?): String {
        if (price == null || price.isNaN() || price.isInfinite()) return "—"
        return when {
            price == 0.0 -> "$0.00"
            price >= 1000.0 -> String.format(Locale.US, "$%,.2f", price)
            price >= 1.0 -> String.format(Locale.US, "$%.2f", price)
            price >= 0.01 -> String.format(Locale.US, "$%.4f", price)
            price >= 0.0001 -> String.format(Locale.US, "$%.6f", price)
            else -> String.format(Locale.US, "$%.8f", price)
        }
    }

    fun formatCompactUsd(amount: Double?): String {
        if (amount == null || amount.isNaN() || amount.isInfinite()) return "—"
        val a = abs(amount)
        val prefix = if (amount < 0) "-$" else "$"
        return when {
            a >= 1_000_000_000.0 -> String.format(Locale.US, "%s%.2fB", prefix, a / 1_000_000_000.0)
            a >= 1_000_000.0 -> String.format(Locale.US, "%s%.2fM", prefix, a / 1_000_000.0)
            a >= 1_000.0 -> String.format(Locale.US, "%s%.2fK", prefix, a / 1_000.0)
            else -> String.format(Locale.US, "%s%.2f", prefix, a)
        }
    }

    fun formatPercentChange(pct: Double?): String {
        if (pct == null || pct.isNaN() || pct.isInfinite()) return "0.00%"
        val sign = if (pct > 0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, pct)
    }

    fun formatPercent(pct: Double?): String {
        if (pct == null || pct.isNaN() || pct.isInfinite()) return "—"
        return String.format(Locale.US, "%.1f%%", pct)
    }

    fun formatTokenAmount(amount: Double, symbol: String = ""): String {
        val formatted = when {
            amount == 0.0 -> "0"
            abs(amount) >= 1_000_000 -> String.format(Locale.US, "%.2fM", amount / 1_000_000.0)
            abs(amount) >= 1000 -> String.format(Locale.US, "%,.2f", amount)
            abs(amount) >= 1 -> String.format(Locale.US, "%.4f", amount).trimEnd('0').trimEnd('.')
            else -> String.format(Locale.US, "%.6f", amount).trimEnd('0').trimEnd('.')
        }
        return if (symbol.isBlank()) formatted else "$formatted $symbol"
    }

    fun shortenAddress(address: String?, prefixLen: Int = 4, suffixLen: Int = 4): String {
        if (address.isNullOrBlank()) return "Not connected"
        if (address.length <= prefixLen + suffixLen + 3) return address
        return "${address.take(prefixLen)}...${address.takeLast(suffixLen)}"
    }

    fun formatRelativeTime(timestampMs: Long): String {
        val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val seconds = diff / 1000L
        val minutes = seconds / 60L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            seconds < 45 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> "${days / 7}w ago"
        }
    }
}
