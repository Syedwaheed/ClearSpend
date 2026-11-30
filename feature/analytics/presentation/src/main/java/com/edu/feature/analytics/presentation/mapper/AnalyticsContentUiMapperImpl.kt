package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.DateFormatter
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapper
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.feature.analytics.domain.model.AnalyticsReport
import com.edu.feature.analytics.domain.model.BillsVsEveryday
import com.edu.feature.analytics.domain.model.CategoryInsight
import com.edu.feature.analytics.domain.model.PercentChange
import com.edu.feature.analytics.presentation.model.AnalyticsContentUi
import com.edu.feature.analytics.presentation.model.AnalyticsHeroUi
import com.edu.feature.analytics.presentation.model.AnalyticsInsightUi
import com.edu.feature.analytics.presentation.model.BillsVsEverydayUi
import com.edu.feature.analytics.presentation.model.CategoryDonutUi
import com.edu.feature.analytics.presentation.model.CategorySliceUi
import java.time.YearMonth
import kotlin.math.abs

class AnalyticsContentUiMapperImpl(
    private val categoryMapper: CategorySliceUiMapper,
    private val paceMapper: SpendingPaceUiMapper,
    private val trendMapper: TrendMonthUiMapper,
    private val merchantMapper: MerchantUiMapper,
    private val amountFormatter: AmountFormatter,
    private val dateFormatter: DateFormatter,
    private val syncTimeMapper: SyncTimeUiMapper,
) : AnalyticsContentUiMapper {

    override fun map(domain: AnalyticsReport): AnalyticsContentUi {
        val months = domain.months
        val month = dateFormatter.formatMonthName(months.selected)
        val previousMonth = dateFormatter.formatMonthName(months.previous)
        val categories = categoryMapper.mapList(domain.categories)
        return AnalyticsContentUi(
            isEmpty = domain.isEmpty,
            monthKey = months.selected.toString(),
            monthLabel = "${dateFormatter.formatMonthShort(months.selected)} ${months.selected.year}",
            earlierMonthKey = months.earlier?.toString(),
            laterMonthKey = months.later?.toString(),
            hero = hero(domain, month, previousMonth, months.previous),
            insight = domain.insight?.let { insight(it, previousMonth) },
            donut = donut(domain, categories, month),
            categories = categories,
            pace = paceMapper.map(domain.pace),
            trend = trendMapper.mapList(domain.trend),
            billsVsEveryday = billsVsEveryday(domain.billsVsEveryday),
            merchants = merchantMapper.mapList(domain.topMerchants),
            merchantsEmptyMessage = "No payments to a named merchant in $month",
            isIncomplete = domain.isIncomplete,
            offlineSyncTime = domain.offlineSince?.let(syncTimeMapper::map),
        )
    }

    private fun hero(report: AnalyticsReport, month: String, previousMonth: String, previous: YearMonth): AnalyticsHeroUi {
        val change = report.spendingChange
        val previousShort = dateFormatter.formatMonthShort(previous)
        return AnalyticsHeroUi(
            title = "Saved in $month",
            formattedSaved = amountFormatter.formatSigned(report.savings.saved),
            savingsRateLabel = report.savings.percentOfIncome?.let { "$it% of income" } ?: "No income this month",
            changeLabel = when (change) {
                is PercentChange.Of ->
                    if (change.percent == 0) "Spending level with $previousShort" else "Spending ${arrowPercent(change.percent)} vs $previousShort"
                PercentChange.FromNothing -> "No spending in $previousMonth"
                PercentChange.Unavailable -> null
            },
            changeTone = change.tone(),
            formattedMoneyIn = amountFormatter.format(report.bars.moneyIn),
            formattedMoneyOut = amountFormatter.format(report.bars.moneyOut),
            moneyInFraction = report.bars.inRatio.toFraction(),
            moneyOutFraction = report.bars.outRatio.toFraction(),
        )
    }

    private fun insight(insight: CategoryInsight, previousMonth: String): AnalyticsInsightUi = when (insight) {
        is CategoryInsight.BiggestChange -> AnalyticsInsightUi(
            title = when {
                insight.percent > 0 -> "${insight.category} up ${insight.percent}% on $previousMonth"
                insight.percent < 0 -> "${insight.category} down ${abs(insight.percent)}% on $previousMonth"
                else -> "${insight.category} unchanged on $previousMonth"
            },
            detail = "Your biggest change this month · ${amountFormatter.format(insight.amount)} spent",
        )
        CategoryInsight.FirstMonth -> AnalyticsInsightUi(
            title = "Your first month of insights",
            detail = "Comparisons appear once there are two months of data",
        )
        CategoryInsight.NothingToCompare -> AnalyticsInsightUi(
            title = "Nothing to compare yet",
            detail = "You spent nothing in these categories in $previousMonth",
        )
    }

    private fun donut(report: AnalyticsReport, categories: List<CategorySliceUi>, month: String): CategoryDonutUi {
        val total = amountFormatter.format(report.bars.moneyOut)
        return CategoryDonutUi(
            formattedTotal = total,
            countLabel = if (categories.size == 1) "1 category" else "${categories.size} categories",
            emptyMessage = "No spending in $month",
            contentDescription = "Donut chart of spending by category. Total spent $total. " +
                categories.joinToString("; ") { "${it.name} ${it.formattedAmount}, ${it.percentLabel}" },
        )
    }

    private fun billsVsEveryday(domain: BillsVsEveryday): BillsVsEverydayUi {
        val bills = amountFormatter.format(domain.bills)
        val everyday = amountFormatter.format(domain.everyday)
        val perDay = "${amountFormatter.format(domain.everydayPerDay)} per day"
        return BillsVsEverydayUi(
            formattedBills = bills,
            billsCaption = when (val count = domain.activeDirectDebits) {
                null -> "Direct Debits and bill payments"
                1 -> "1 active Direct Debit"
                else -> "$count active Direct Debits"
            },
            formattedEveryday = everyday,
            perDayLabel = perDay,
            billsFraction = domain.billsShare.toFraction(),
            hasSpending = domain.bills.signum() + domain.everyday.signum() > 0,
            contentDescription = "Bills $bills, everyday spending $everyday, $perDay",
        )
    }
}
