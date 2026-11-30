package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.feature.analytics.domain.model.CategorySlice
import java.math.BigDecimal
import java.time.Clock
import java.time.YearMonth

/**
 * Donut and list (DESIGN_SPEC §4 · 17): the month's DEBITs grouped by
 * `transaction_classification[0]`, largest first (ties by name), each with its
 * change against the same category last month.
 */
class GetCategoryBreakdownUseCase(
    private val clock: Clock,
) {

    operator fun invoke(transactions: List<Transaction>, month: YearMonth, hasPreviousData: Boolean): List<CategorySlice> {
        val current = totalsByCategory(transactions.settledIn(month, clock.zone))
        val previous = totalsByCategory(transactions.settledIn(month.minusMonths(1), clock.zone))
        val monthTotal = current.values.fold(BigDecimal.ZERO, BigDecimal::add)
        val colorOrder = totalsByCategory(transactions.filter { !it.isPending }).ranked().map { it.first }

        return current.ranked().map { (name, amount) ->
            CategorySlice(
                name = name,
                amount = amount,
                share = ratioOf(amount, monthTotal),
                sharePercent = wholePercent(amount, monthTotal),
                change = percentChange(amount, previous[name] ?: BigDecimal.ZERO, hasPreviousData),
                colorIndex = colorOrder.indexOf(name),
            )
        }
    }

    private fun totalsByCategory(transactions: List<Transaction>): Map<String, BigDecimal> =
        transactions.debits()
            .groupBy { it.topCategory }
            .mapValues { (_, rows) -> rows.total() }
            .filterValues { it.signum() > 0 }

    private fun Map<String, BigDecimal>.ranked(): List<Pair<String, BigDecimal>> =
        toList().sortedWith(compareByDescending<Pair<String, BigDecimal>> { it.second }.thenBy { it.first })
}
