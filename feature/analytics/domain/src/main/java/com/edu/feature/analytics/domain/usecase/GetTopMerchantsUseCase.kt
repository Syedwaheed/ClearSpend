package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.feature.analytics.domain.model.MerchantSpend
import java.math.BigDecimal
import java.time.Clock
import java.time.YearMonth

/**
 * Top merchants (DESIGN_SPEC §4 · 17): the month's DEBITs grouped by
 * `merchant_name` (rows without one are left out), Σ and count, top 5.
 * Equal amounts rank by payment count, then name.
 */
class GetTopMerchantsUseCase(
    private val clock: Clock,
) {

    operator fun invoke(transactions: List<Transaction>, month: YearMonth): List<MerchantSpend> {
        val ranked = transactions.settledIn(month, clock.zone).debits()
            .mapNotNull { row -> row.merchantName?.trim()?.takeIf(String::isNotEmpty)?.let { it to row } }
            .groupBy({ (name, _) -> name.lowercase() })
            .map { (_, entries) -> Merchant(entries.first().first, entries.map { it.second }.total(), entries.size) }
            .filter { it.amount.signum() > 0 }
            .sortedWith(
                compareByDescending<Merchant> { it.amount }
                    .thenByDescending { it.count }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
            )
            .take(LIMIT)
        val largest = ranked.firstOrNull()?.amount ?: return emptyList()
        return ranked.map { MerchantSpend(it.name, it.amount, it.count, ratioOf(it.amount, largest)) }
    }

    private data class Merchant(val name: String, val amount: BigDecimal, val count: Int)

    companion object {
        const val LIMIT = 5
    }
}
