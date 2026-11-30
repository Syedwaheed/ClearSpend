package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.MonthTotals
import com.edu.feature.analytics.domain.model.Savings

/** Saved = Σ CREDIT − Σ DEBIT; % of income = saved ÷ Σ CREDIT (DESIGN_SPEC §4 · 17). */
class GetSavingsUseCase {

    operator fun invoke(totals: MonthTotals): Savings = Savings(
        saved = totals.saved,
        percentOfIncome = if (totals.moneyIn.signum() == 0) null else wholePercent(totals.saved, totals.moneyIn),
    )
}
