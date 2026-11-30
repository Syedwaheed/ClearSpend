package com.edu.core.presentation.ui.formatter

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

class AmountFormatterImpl(
    private val locale: Locale,
) : AmountFormatter {

    private val currencyFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    override fun format(amount: BigDecimal): String = currencyFormat.format(amount)

    override fun formatSigned(amount: BigDecimal): String {
        val formatted = currencyFormat.format(amount)
        return if (amount.signum() >= 0) "+$formatted" else formatted
    }

    override fun formatSignedWhole(amount: BigDecimal): String {
        // Rounded first so that -0.40 reads "+£0", never "-£0".
        val rounded = amount.setScale(0, RoundingMode.HALF_UP)
        val formatted = NumberFormat.getCurrencyInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }.format(rounded)
        return if (rounded.signum() >= 0) "+$formatted" else formatted
    }
}
