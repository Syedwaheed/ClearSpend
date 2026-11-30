package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.feature.analytics.domain.model.TrendMonth
import java.math.BigDecimal
import java.time.YearMonth

/** "Last 6 months": in / out / saved per month, bars scaled to the largest value of all. */
class GetMonthlyTrendUseCase(
    private val getMonthTotals: GetMonthTotalsUseCase,
) {

    operator fun invoke(transactions: List<Transaction>, months: List<YearMonth>, selected: YearMonth): List<TrendMonth> {
        val totals = months.map { getMonthTotals(transactions, it) }
        val largest = totals.fold(BigDecimal.ZERO) { max, month -> max.max(month.moneyIn).max(month.moneyOut) }
        return totals.map {
            TrendMonth(
                totals = it,
                inRatio = ratioOf(it.moneyIn, largest),
                outRatio = ratioOf(it.moneyOut, largest),
                isSelected = it.month == selected,
            )
        }
    }
}
