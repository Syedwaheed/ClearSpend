package com.edu.feature.analytics.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.usecase.GetNextPaymentDateUseCase
import com.edu.core.presentation.designsystem.ClearSpendTheme
import com.edu.core.presentation.ui.ClearSpendBottomNav
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import com.edu.core.presentation.ui.formatter.DateFormatterImpl
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapperImpl
import com.edu.feature.analytics.domain.model.AnalyticsData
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
import com.edu.feature.analytics.presentation.analytics.AnalyticsAction
import com.edu.feature.analytics.presentation.analytics.AnalyticsContent
import com.edu.feature.analytics.presentation.analytics.AnalyticsTestTags
import com.edu.feature.analytics.presentation.analytics.AnalyticsUiState
import com.edu.feature.analytics.presentation.bills.BillsContent
import com.edu.feature.analytics.presentation.bills.BillsTestTags
import com.edu.feature.analytics.presentation.bills.BillsUiState
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.BillsContentUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.CategorySliceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.DirectDebitRowUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.MerchantUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.SpendingPaceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.StandingOrderRowUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.TrendMonthUiMapperImpl
import com.edu.feature.analytics.presentation.model.BillsTabUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * Renders Analytics and Bills (screens 17-20) with the real composables, fed
 * through the real use cases and mappers, and saves a PNG of each to the app's
 * external files dir for side-by-side comparison with designs/screens. All
 * values are test fixtures. For a full-length capture of screen 17, give the
 * device a tall display (`adb shell wm size 1030x5300; wm density 420`).
 */
class AnalyticsScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private val clock = Clock.fixed(Instant.parse("2026-06-30T12:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 6, 30)
    private val amounts = AmountFormatterImpl(Locale.UK)
    private val dates = DateFormatterImpl(Locale.UK, clock)
    private val syncTimes = SyncTimeUiMapperImpl(dates)

    private var nextId = 0

    private fun tx(
        month: Int,
        day: Int,
        amount: String,
        category: String,
        merchant: String?,
        type: TransactionCategory = TransactionCategory.PURCHASE,
    ): Transaction {
        val value = BigDecimal(amount)
        return Transaction(
            transactionId = "t${nextId++}",
            accountId = "acc-1",
            timestamp = Instant.parse("2026-%02d-%02dT10:00:00Z".format(month, day)),
            description = "fixture",
            merchantName = merchant,
            amount = value,
            transactionType = if (value.signum() < 0) TransactionType.DEBIT else TransactionType.CREDIT,
            transactionCategory = type,
            classification = listOf(category),
        )
    }

    private fun history(): List<Transaction> {
        val june = listOf(
            tx(6, 1, "1450.42", "Income", null, TransactionCategory.CREDIT),
            tx(6, 2, "-56.99", "Shopping", "Tesco"),
            tx(6, 5, "-50.00", "Shopping", "Tesco"),
            tx(6, 9, "-73.18", "Shopping", "Amazon"),
            tx(6, 12, "-27.28", "Shopping", "Argos"),
            tx(6, 3, "-24.50", "Bills", "EDF Energy", TransactionCategory.DIRECT_DEBIT),
            tx(6, 17, "-80.30", "Bills", "AXA Wealth", TransactionCategory.DIRECT_DEBIT),
            tx(6, 20, "-54.44", "Bills", "Council", TransactionCategory.BILL_PAYMENT),
            tx(6, 7, "-50.00", "Food", "Tesco"),
            tx(6, 14, "-48.18", "Food", "Greggs"),
            tx(6, 24, "-40.00", "Food", "Greggs"),
            tx(6, 10, "-200.82", "Transfers", null, TransactionCategory.TRANSFER),
            tx(6, 18, "-141.54", "ATM", null, TransactionCategory.ATM),
        )
        val earlier = listOf(
            Triple(1, "1500.00", "1000.00"),
            Triple(2, "1500.00", "1170.00"),
            Triple(3, "1500.00", "930.00"),
            Triple(4, "1500.00", "1390.00"),
        ).flatMap { (month, moneyIn, moneyOut) ->
            listOf(
                tx(month, 1, moneyIn, "Income", null, TransactionCategory.CREDIT),
                tx(month, 12, "-$moneyOut", "Shopping", "Tesco"),
            )
        }
        val may = listOf(tx(5, 1, "1450.00", "Income", null, TransactionCategory.CREDIT)) +
            listOf("Shopping" to "238.45", "Bills" to "173.09", "Food" to "200.26", "Transfers" to "251.03", "ATM" to "147.44")
                .flatMapIndexed { index, (category, total) ->
                    val half = BigDecimal(total).divide(BigDecimal(2), 2, java.math.RoundingMode.DOWN)
                    listOf(
                        tx(5, 3 + index * 2, "-$half", category, "Tesco"),
                        tx(5, 17 + index * 2, "-${BigDecimal(total) - half}", category, "Amazon"),
                    )
                }
        return june + may + earlier
    }

    private val directDebits = listOf(
        Triple("EDF Energy", "24.50", "2026-06-10"),
        Triple("AA Insurance", "12.73", "2026-06-17"),
        Triple("AXA Wealth Ltd", "40.00", "2026-06-17"),
        Triple("Men's Health", "24.50", "2026-06-25"),
        Triple("Animal Friends", "3.07", "2026-06-04"),
    ).map { (name, amount, previous) ->
        DirectDebit(name, "acc-1", name, DirectDebitStatus.ACTIVE, BigDecimal(amount), Instant.parse("${previous}T06:00:00Z"))
    } + DirectDebit(
        "old", "acc-1", "Old Gym", DirectDebitStatus.INACTIVE, BigDecimal("19.99"), Instant.parse("2026-01-10T06:00:00Z"),
    )

    private val standingOrders = listOf(
        Triple("Rent — Landlord", "850.00", "2026-07-01"),
        Triple("Savings Account 1", "200.00", "2026-07-08"),
        Triple("Family Support", "100.00", "2026-07-15"),
    ).map { (payee, amount, next) ->
        StandingOrder(
            payee, "acc-1", payee, if (payee.startsWith("Rent")) "FLAT 2" else null, StandingOrderFrequency.MONTHLY,
            LocalDate.parse(next), BigDecimal(amount),
        )
    }

    private fun analyticsState(transactions: List<Transaction> = history()): AnalyticsUiState {
        val totals = GetMonthTotalsUseCase(clock)
        val report = GetAnalyticsReportUseCase(
            GetAnalyticsMonthsUseCase(), totals, GetSavingsUseCase(), GetCashFlowBarsUseCase(), GetSpendingChangeUseCase(),
            GetCategoryBreakdownUseCase(clock), GetCategoryInsightUseCase(), GetSpendingPaceUseCase(clock),
            GetMonthlyTrendUseCase(totals), GetBillsVsEverydayUseCase(clock), GetTopMerchantsUseCase(clock),
        )(
            AnalyticsData(today.minusMonths(6), today, transactions, RecurringPayments(directDebits, standingOrders)),
            selected = null,
        )
        val content = AnalyticsContentUiMapperImpl(
            CategorySliceUiMapperImpl(amounts), SpendingPaceUiMapperImpl(amounts, dates),
            TrendMonthUiMapperImpl(amounts, dates), MerchantUiMapperImpl(amounts), amounts, dates, syncTimes,
        ).map(report)
        return AnalyticsUiState(selectedMonthKey = content.monthKey, content = content)
    }

    private fun billsState(
        payments: RecurringPayments = RecurringPayments(directDebits, standingOrders),
        tab: BillsTabUi = BillsTabUi.DIRECT_DEBITS,
    ): BillsUiState {
        val overview = GetBillsOverviewUseCase(NormaliseToMonthlyUseCase(), GetNextPaymentDateUseCase(), clock)(payments)
        val content = BillsContentUiMapperImpl(
            DirectDebitRowUiMapperImpl(amounts, dates), StandingOrderRowUiMapperImpl(amounts, dates), amounts, syncTimes,
        ).map(overview)
        return BillsUiState(selectedTab = tab, content = content)
    }

    private fun render(content: @Composable () -> Unit) = rule.setContent { ClearSpendTheme(darkTheme = false) { content() } }

    private fun save(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)!!
        File(dir, "analytics-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun analytics(name: String, state: AnalyticsUiState, expectText: String) {
        render {
            Box(Modifier.fillMaxSize()) {
                AnalyticsContent(state = state, onAction = {})
                ClearSpendBottomNav(selectedTab = 4, onTabSelected = {}, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
        rule.onAllNodesWithText(expectText)[0].assertIsDisplayed()
        save(name)
    }

    private fun bills(name: String, state: BillsUiState, expectText: String) {
        render { BillsContent(state = state, onAction = {}, onBack = {}) }
        rule.onAllNodesWithText(expectText)[0].assertIsDisplayed()
        save(name)
    }

    @Test fun s17_analytics() = analytics("17", analyticsState(), "+£603.19")

    @Test fun s18_categoryFocused() = analytics("18", analyticsState().copy(focusedCategory = "Shopping"), "24% of spending")

    @Test fun analyticsError() = analytics("17-error", AnalyticsUiState(hasError = true), "Couldn't load your data")

    @Test fun analyticsEmpty() = analytics("17-empty", analyticsState(emptyList()), "No transactions yet")

    @Test
    fun analyticsLoading() {
        rule.mainClock.autoAdvance = false
        render { AnalyticsContent(state = AnalyticsUiState(isLoading = true), onAction = {}) }
        rule.onNodeWithTag(AnalyticsTestTags.SKELETON).assertIsDisplayed()
        save("17-loading")
    }

    @Test fun s19_directDebits() = bills("19", billsState(), "£104.80/month")

    @Test fun s20_standingOrders() = bills("20", billsState(tab = BillsTabUi.STANDING_ORDERS), "£1,150.00/month")

    @Test fun billsEmpty() = bills("19-empty", billsState(RecurringPayments(emptyList(), emptyList())), "No direct debits")

    @Test fun billsTabError() = bills(
        "20-error",
        billsState(RecurringPayments(directDebits, null), BillsTabUi.STANDING_ORDERS),
        "Couldn't load your data",
    )

    @Test
    fun billsLoading() {
        rule.mainClock.autoAdvance = false
        render { BillsContent(state = BillsUiState(isLoading = true), onAction = {}, onBack = {}) }
        rule.onNodeWithTag(BillsTestTags.SKELETON).assertIsDisplayed()
        save("19-loading")
    }

    @Test
    fun tappingADonutSegmentFocusesItsCategory() {
        val actions = mutableListOf<AnalyticsAction>()
        val state = analyticsState()
        render { AnalyticsContent(state = state, onAction = actions::add) }
        val first = state.content!!.categories.first().name

        // Just clockwise of 12 o'clock, on the ring: the first (largest) segment.
        rule.onNodeWithTag(AnalyticsTestTags.DONUT).performScrollTo().performTouchInput {
            val ring = width * 66f / 170f
            click(Offset(centerX + ring * 0.17f, centerY - ring * 0.98f))
        }

        assertEquals(listOf<AnalyticsAction>(AnalyticsAction.CategoryTapped(first)), actions)
    }

    @Test
    fun tappingTheDonutCentreClearsTheFocus() {
        val actions = mutableListOf<AnalyticsAction>()
        render { AnalyticsContent(state = analyticsState(), onAction = actions::add) }

        rule.onNodeWithTag(AnalyticsTestTags.DONUT).performScrollTo().performTouchInput { click(center) }

        assertEquals(listOf<AnalyticsAction>(AnalyticsAction.CategoryFocusCleared), actions)
    }

    @Test
    fun tappingAMonthColumnSelectsIt() {
        val actions = mutableListOf<AnalyticsAction>()
        render { AnalyticsContent(state = analyticsState(), onAction = actions::add) }

        rule.onNodeWithContentDescription("March 2026", substring = true).performScrollTo().performClick()

        assertEquals(listOf<AnalyticsAction>(AnalyticsAction.MonthSelected("2026-03")), actions)
    }

    @Test
    fun theDonutHasASpokenSummary() {
        render { AnalyticsContent(state = analyticsState(), onAction = {}) }

        rule.onNodeWithContentDescription("Donut chart of spending by category", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun thePreviousArrowRequestsLastMonth() {
        val actions = mutableListOf<AnalyticsAction>()
        render { AnalyticsContent(state = analyticsState(), onAction = actions::add) }

        rule.onNodeWithContentDescription("Previous month").performClick()

        assertEquals(listOf<AnalyticsAction>(AnalyticsAction.MonthSelected("2026-05")), actions)
    }

    @Test
    fun theNextArrowIsDisabledOnTheCurrentMonth() {
        val actions = mutableListOf<AnalyticsAction>()
        render { AnalyticsContent(state = analyticsState(), onAction = actions::add) }

        rule.onNodeWithContentDescription("Next month").performClick()
        rule.onNodeWithText("Jun 2026").assertIsDisplayed()

        assertEquals(emptyList<AnalyticsAction>(), actions)
    }
}
