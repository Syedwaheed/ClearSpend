package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.CashFlowBars
import com.edu.feature.analytics.domain.model.MonthTotals

/** The money in / money out bars, scaled to whichever is larger. */
class GetCashFlowBarsUseCase {

    operator fun invoke(totals: MonthTotals): CashFlowBars {
        val largest = totals.moneyIn.max(totals.moneyOut)
        return CashFlowBars(
            moneyIn = totals.moneyIn,
            moneyOut = totals.moneyOut,
            inRatio = ratioOf(totals.moneyIn, largest),
            outRatio = ratioOf(totals.moneyOut, largest),
        )
    }
}
