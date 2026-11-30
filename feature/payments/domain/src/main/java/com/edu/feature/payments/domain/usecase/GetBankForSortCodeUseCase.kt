package com.edu.feature.payments.domain.usecase

/**
 * Sort code → bank name from a small local table (TrueLayer has no such
 * lookup). Exact six-digit entries win over the two-digit prefix; an unknown
 * code returns null so the UI hides the "Sort code belongs to" line.
 */
class GetBankForSortCodeUseCase {

    operator fun invoke(sortCode: String): String? {
        val digits = sortCode.filter { it.isDigit() }
        if (digits.length != 6) return null
        return EXACT[digits] ?: PREFIX[digits.take(2)]
    }

    private companion object {
        val EXACT = mapOf(
            "040004" to "Monzo",
            "040075" to "Monzo",
            "042909" to "Revolut",
            "608371" to "Starling Bank",
        )
        val PREFIX = mapOf(
            "07" to "Nationwide",
            "08" to "The Co-operative Bank",
            "09" to "Santander",
            "11" to "Halifax",
            "20" to "Barclays",
            "30" to "Lloyds Bank",
            "40" to "HSBC",
            "60" to "NatWest",
            "77" to "Lloyds Bank",
            "83" to "Royal Bank of Scotland",
            "87" to "TSB",
        )
    }
}
