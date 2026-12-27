package com.example.service

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class KauriCurrency(
    val code: String,
    val label: String,
    val symbol: String,
    val decimals: Int,
    val symbolAfter: Boolean,
    val quickIncrements: List<Long>
) {
    XOF(
        code = "XOF",
        label = "Franc CFA (BCEAO)",
        symbol = "FCFA",
        decimals = 0,
        symbolAfter = true,
        quickIncrements = listOf(500L, 1_000L, 2_000L, 5_000L, 10_000L)
    ),
    XAF(
        code = "XAF",
        label = "Franc CFA (BEAC)",
        symbol = "FCFA",
        decimals = 0,
        symbolAfter = true,
        quickIncrements = listOf(500L, 1_000L, 2_000L, 5_000L, 10_000L)
    ),
    EUR(
        code = "EUR",
        label = "Euro",
        symbol = "€",
        decimals = 2,
        symbolAfter = true,
        quickIncrements = listOf(5L, 10L, 20L, 50L, 100L)
    ),
    USD(
        code = "USD",
        label = "Dollar américain",
        symbol = "$",
        decimals = 2,
        symbolAfter = false,
        quickIncrements = listOf(5L, 10L, 20L, 50L, 100L)
    ),
    CAD(
        code = "CAD",
        label = "Dollar canadien",
        symbol = "$ CA",
        decimals = 2,
        symbolAfter = true,
        quickIncrements = listOf(5L, 10L, 20L, 50L, 100L)
    ),
    MAD(
        code = "MAD",
        label = "Dirham marocain",
        symbol = "DH",
        decimals = 2,
        symbolAfter = true,
        quickIncrements = listOf(20L, 50L, 100L, 200L, 500L)
    ),
    CHF(
        code = "CHF",
        label = "Franc suisse",
        symbol = "CHF",
        decimals = 2,
        symbolAfter = true,
        quickIncrements = listOf(5L, 10L, 20L, 50L, 100L)
    );

    companion object {
        fun fromCode(code: String?): KauriCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: XOF
    }
}

object CurrencyFormatter {
    private val frenchSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }

    fun format(
        amount: Double,
        currency: KauriCurrency = KauriCurrency.XOF,
        showSign: Boolean = false,
        discreet: Boolean = false,
        compact: Boolean = false
    ): String {
        if (discreet) {
            return if (currency.symbolAfter) "•••••• ${currency.symbol}" else "${currency.symbol} ••••••"
        }
        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        val absValue = abs(amount)

        if (compact && absValue >= 1_000_000.0) {
            val millions = absValue / 1_000_000.0
            val str = DecimalFormat("0.#", frenchSymbols).format(millions)
            return "$sign${str}M ${currency.symbol}"
        }
        if (compact && absValue >= 10_000.0) {
            val thousands = absValue / 1_000.0
            val str = DecimalFormat("0.#", frenchSymbols).format(thousands)
            return "$sign${str}k ${currency.symbol}"
        }

        val formattedNumber = if (currency.decimals == 0) {
            DecimalFormat("#,##0", frenchSymbols).format(absValue.roundToLong())
        } else {
            DecimalFormat("#,##0.00", frenchSymbols).format(absValue)
        }
        return if (currency.symbolAfter) {
            "$sign$formattedNumber ${currency.symbol}"
        } else {
            "$sign${currency.symbol}$formattedNumber"
        }
    }

    fun formatPlain(amount: Double, currency: KauriCurrency): String {
        return if (currency.decimals == 0) {
            amount.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount).removeSuffix(".00")
        }
    }
}
