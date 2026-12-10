package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.feature.analytics.domain.model.SpendingPace
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/**
 * Spending pace (DESIGN_SPEC §4 · 17): cumulative Σ DEBIT per day for the
 * month against the previous month. The current month's line stops at today.
 */
class GetSpendingPaceUseCase(
    private val clock: Clock,
) {

    operator fun invoke(transactions: List<Transaction>, month: YearMonth, hasPreviousData: Boolean): SpendingPace {
        val today = LocalDate.now(clock)
        val lastDay = if (month == YearMonth.from(today)) today.dayOfMonth else month.lengthOfMonth()
        val previousMonth = month.minusMonths(1)
        val current = cumulative(transactions, month, lastDay)
        val previous = if (hasPreviousData) cumulative(transactions, previousMonth, previousMonth.lengthOfMonth()) else null
        val comparisonDay = minOf(MID_MONTH_DAY, lastDay)
        return SpendingPace(
            month = month,
            previousMonth = previousMonth,
            current = current,
            previous = previous,
            axisDays = maxOf(month.lengthOfMonth(), previous?.size ?: 0),
            comparisonDay = comparisonDay,
            difference = previous?.let { current[comparisonDay - 1] - it[minOf(comparisonDay, it.size) - 1] },
        )
    }

    private fun cumulative(transactions: List<Transaction>, month: YearMonth, days: Int): List<BigDecimal> {
        val byDay = transactions.settledIn(month, clock.zone).debits().groupBy { it.localDate(clock.zone).dayOfMonth }
        var running = BigDecimal.ZERO
        return (1..days).map { day ->
            running += byDay[day].orEmpty().total()
            running
        }
    }

    companion object {
        const val MID_MONTH_DAY = 15
    }
}
