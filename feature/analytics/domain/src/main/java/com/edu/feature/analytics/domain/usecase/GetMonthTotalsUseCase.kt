package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.feature.analytics.domain.model.MonthTotals
import java.time.Clock
import java.time.YearMonth

/** Σ CREDIT and Σ DEBIT of one calendar month. */
class GetMonthTotalsUseCase(
    private val clock: Clock,
) {

    operator fun invoke(transactions: List<Transaction>, month: YearMonth): MonthTotals {
        val rows = transactions.settledIn(month, clock.zone)
        return MonthTotals(month = month, moneyIn = rows.credits().total(), moneyOut = rows.debits().total())
    }
}
