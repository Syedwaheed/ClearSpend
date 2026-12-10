package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.AnalyticsReport
import java.time.YearMonth

/** Runs every analytics derivation for one month of the fetched range (screens 17/18). */
class GetAnalyticsReportUseCase(
    private val getMonths: GetAnalyticsMonthsUseCase,
    private val getMonthTotals: GetMonthTotalsUseCase,
    private val getSavings: GetSavingsUseCase,
    private val getCashFlowBars: GetCashFlowBarsUseCase,
    private val getSpendingChange: GetSpendingChangeUseCase,
    private val getCategoryBreakdown: GetCategoryBreakdownUseCase,
    private val getCategoryInsight: GetCategoryInsightUseCase,
    private val getSpendingPace: GetSpendingPaceUseCase,
    private val getMonthlyTrend: GetMonthlyTrendUseCase,
    private val getBillsVsEveryday: GetBillsVsEverydayUseCase,
    private val getTopMerchants: GetTopMerchantsUseCase,
) {

    /** [selected] null, or outside the range, means the nearest selectable month. */
    operator fun invoke(data: AnalyticsData, selected: YearMonth?): AnalyticsReport {
        val months = getMonths(data.from, data.to, selected)
        val month = months.selected
        val totals = getMonthTotals(data.transactions, month)
        val categories = getCategoryBreakdown(data.transactions, month, months.hasPreviousData)
        return AnalyticsReport(
            isEmpty = data.transactions.none { !it.isPending },
            months = months,
            savings = getSavings(totals),
            bars = getCashFlowBars(totals),
            spendingChange = getSpendingChange(
                current = totals,
                previous = getMonthTotals(data.transactions, months.previous),
                hasPreviousData = months.hasPreviousData,
            ),
            insight = getCategoryInsight(categories, months.hasPreviousData),
            categories = categories,
            pace = getSpendingPace(data.transactions, month, months.hasPreviousData),
            trend = getMonthlyTrend(data.transactions, months.months, month),
            billsVsEveryday = getBillsVsEveryday(data.transactions, month, data.recurring.directDebits),
            topMerchants = getTopMerchants(data.transactions, month),
            isIncomplete = data.isIncomplete,
            offlineSince = data.offlineSince,
        )
    }
}
