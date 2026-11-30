package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.MonthTotals
import com.edu.feature.analytics.domain.model.PercentChange

/** "Spending ↓ 16% vs May": this month's Σ DEBIT against last month's. */
class GetSpendingChangeUseCase {

    operator fun invoke(current: MonthTotals, previous: MonthTotals, hasPreviousData: Boolean): PercentChange =
        percentChange(current.moneyOut, previous.moneyOut, hasPreviousData)
}
