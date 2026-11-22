package com.edu.feature.payments.domain.usecase

/**
 * Keeps typed text a valid money amount: digits and at most one decimal
 * point, two decimal places, seven whole digits, no leading zeros.
 */
class SanitiseAmountInputUseCase {

    operator fun invoke(raw: String): String {
        val cleaned = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
        val dot = cleaned.indexOf('.')
        val whole = (if (dot >= 0) cleaned.substring(0, dot) else cleaned).take(MAX_WHOLE_DIGITS)
        val wholeTrimmed = whole.trimStart('0').ifEmpty { if (dot >= 0 || whole.isNotEmpty()) "0" else "" }
        if (dot < 0) return wholeTrimmed
        val fraction = cleaned.substring(dot + 1).filter { it.isDigit() }.take(2)
        return "$wholeTrimmed.$fraction"
    }

    private companion object {
        const val MAX_WHOLE_DIGITS = 7
    }
}
