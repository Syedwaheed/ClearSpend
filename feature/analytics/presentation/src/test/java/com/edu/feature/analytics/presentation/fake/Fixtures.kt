package com.edu.feature.analytics.presentation.fake

import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.usecase.GetNextPaymentDateUseCase
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import com.edu.core.presentation.ui.formatter.DateFormatterImpl
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapperImpl
import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.AnalyticsReport
import com.edu.feature.analytics.domain.model.BillsOverview
import com.edu.feature.analytics.domain.model.RecurringPayments
import com.edu.feature.analytics.domain.usecase.GetAnalyticsMonthsUseCase
import com.edu.feature.analytics.domain.usecase.GetAnalyticsReportUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsOverviewUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsVsEverydayUseCase
import com.edu.feature.analytics.domain.usecase.GetCashFlowBarsUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryBreakdownUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryInsightUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthTotalsUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthlyTrendUseCase
import com.edu.feature.analytics.domain.usecase.GetSavingsUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingChangeUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingPaceUseCase
import com.edu.feature.analytics.domain.usecase.GetTopMerchantsUseCase
import com.edu.feature.analytics.domain.usecase.NormaliseToMonthlyUseCase
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapper
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.BillsContentUiMapper
import com.edu.feature.analytics.presentation.mapper.CategorySliceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.MerchantUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.SpendingPaceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.TrendMonthUiMapperImpl
import com.edu.feature.analytics.presentation.model.AnalyticsContentUi
import com.edu.feature.analytics.presentation.model.AnalyticsHeroUi
import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.BillsTabContentUi
import com.edu.feature.analytics.presentation.model.BillsVsEverydayUi
import com.edu.feature.analytics.presentation.model.CategoryDonutUi
import com.edu.feature.analytics.presentation.model.ChangeToneUi
import com.edu.feature.analytics.presentation.model.SpendingPaceUi
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** "Now" for every test: 30 November 2026, 12:00 UTC. */
val CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC)
val TODAY: LocalDate = LocalDate.of(2026, 11, 30)

val amountFormatter = AmountFormatterImpl(Locale.UK)
val dateFormatter = DateFormatterImpl(Locale.UK, CLOCK)
val syncTimeMapper = SyncTimeUiMapperImpl(dateFormatter)

fun tx(
    id: String,
    day: String,
    amount: String,
    category: String = "Shopping",
    merchant: String? = "Tesco",
    type: TransactionCategory = TransactionCategory.PURCHASE,
): Transaction {
    val value = BigDecimal(amount)
    return Transaction(
        transactionId = id,
        accountId = "acc-1",
        timestamp = Instant.parse("${day}T10:00:00Z"),
        description = "fixture",
        merchantName = merchant,
        amount = value,
        transactionType = if (value.signum() < 0) TransactionType.DEBIT else TransactionType.CREDIT,
        transactionCategory = type,
        classification = listOf(category),
    )
}

fun analyticsData(transactions: List<Transaction> = emptyList()) = AnalyticsData(
    from = TODAY.minusMonths(6),
    to = TODAY,
    transactions = transactions,
    recurring = RecurringPayments(emptyList(), emptyList()),
)

fun reportUseCase(): GetAnalyticsReportUseCase {
    val totals = GetMonthTotalsUseCase(CLOCK)
    return GetAnalyticsReportUseCase(
        getMonths = GetAnalyticsMonthsUseCase(),
        getMonthTotals = totals,
        getSavings = GetSavingsUseCase(),
        getCashFlowBars = GetCashFlowBarsUseCase(),
        getSpendingChange = GetSpendingChangeUseCase(),
        getCategoryBreakdown = GetCategoryBreakdownUseCase(CLOCK),
        getCategoryInsight = GetCategoryInsightUseCase(),
        getSpendingPace = GetSpendingPaceUseCase(CLOCK),
        getMonthlyTrend = GetMonthlyTrendUseCase(totals),
        getBillsVsEveryday = GetBillsVsEverydayUseCase(CLOCK),
        getTopMerchants = GetTopMerchantsUseCase(CLOCK),
    )
}

fun billsOverviewUseCase() = GetBillsOverviewUseCase(NormaliseToMonthlyUseCase(), GetNextPaymentDateUseCase(), CLOCK)

val realContentMapper = AnalyticsContentUiMapperImpl(
    categoryMapper = CategorySliceUiMapperImpl(amountFormatter),
    paceMapper = SpendingPaceUiMapperImpl(amountFormatter, dateFormatter),
    trendMapper = TrendMonthUiMapperImpl(amountFormatter, dateFormatter),
    merchantMapper = MerchantUiMapperImpl(amountFormatter),
    amountFormatter = amountFormatter,
    dateFormatter = dateFormatter,
    syncTimeMapper = syncTimeMapper,
)

fun contentUi(monthKey: String) = AnalyticsContentUi(
    isEmpty = false,
    monthKey = monthKey,
    monthLabel = monthKey,
    earlierMonthKey = null,
    laterMonthKey = null,
    hero = AnalyticsHeroUi("", "", "", null, ChangeToneUi.NEUTRAL, "", "", 0f, 0f),
    insight = null,
    donut = CategoryDonutUi("", "", "", ""),
    categories = emptyList(),
    pace = SpendingPaceUi("", "", null, emptyList(), emptyList(), 30, emptyList(), ""),
    trend = emptyList(),
    billsVsEveryday = BillsVsEverydayUi("", "", "", "", 0f, false, ""),
    merchants = emptyList(),
    merchantsEmptyMessage = "",
    isIncomplete = false,
    offlineSyncTime = null,
)

/** No formatting: only says which month was mapped. */
class FakeAnalyticsContentUiMapper : AnalyticsContentUiMapper {
    override fun map(domain: AnalyticsReport) = contentUi(domain.months.selected.toString())
}

fun billsContentUi(overview: BillsOverview) = BillsContentUi(
    directDebits = overview.directDebits?.let { BillsTabContentUi("dd-${it.rows.size}", null, emptyList()) },
    standingOrders = overview.standingOrders?.let { BillsTabContentUi("so-${it.rows.size}", null, emptyList()) },
    isIncomplete = overview.isIncomplete,
    offlineSyncTime = null,
)

class FakeBillsContentUiMapper : BillsContentUiMapper {
    override fun map(domain: BillsOverview) = billsContentUi(domain)
}
