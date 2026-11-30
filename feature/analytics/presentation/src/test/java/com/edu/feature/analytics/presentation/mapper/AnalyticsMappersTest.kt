package com.edu.feature.analytics.presentation.mapper

import com.edu.feature.analytics.domain.model.AnalyticsReport
import com.edu.feature.analytics.domain.model.CategorySlice
import com.edu.feature.analytics.domain.model.MerchantSpend
import com.edu.feature.analytics.domain.model.MonthTotals
import com.edu.feature.analytics.domain.model.PercentChange
import com.edu.feature.analytics.domain.model.SpendingPace
import com.edu.feature.analytics.domain.model.TrendMonth
import com.edu.feature.analytics.presentation.fake.amountFormatter
import com.edu.feature.analytics.presentation.fake.analyticsData
import com.edu.feature.analytics.presentation.fake.dateFormatter
import com.edu.feature.analytics.presentation.fake.realContentMapper
import com.edu.feature.analytics.presentation.fake.reportUseCase
import com.edu.feature.analytics.presentation.fake.tx
import com.edu.feature.analytics.presentation.model.ChangeToneUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth

class CategorySliceUiMapperImplTest {

    private val mapper = CategorySliceUiMapperImpl(amountFormatter)
    private val slice = CategorySlice("Food", BigDecimal("138.18"), BigDecimal("0.1631"), 16, PercentChange.Of(-31), 0)

    @Test
    fun `Should format the amount`() {
        assertEquals("£138.18", mapper.map(slice).formattedAmount)
    }

    @Test
    fun `Should point a fall downwards`() {
        assertEquals("↓ 31%", mapper.map(slice).changeLabel)
    }

    @Test
    fun `Should tone a rise as up`() {
        assertEquals(ChangeToneUi.UP, mapper.map(slice.copy(change = PercentChange.Of(5))).changeTone)
    }

    @Test
    fun `Should label a category with nothing last month as new`() {
        assertEquals("New", mapper.map(slice.copy(change = PercentChange.FromNothing)).changeLabel)
    }

    @Test
    fun `Should dash an unavailable comparison`() {
        assertEquals("—", mapper.map(slice.copy(change = PercentChange.Unavailable)).changeLabel)
    }

    @Test
    fun `Should caption the focused donut`() {
        assertEquals("16% of spending", mapper.map(slice).focusCaption)
    }

    @Test
    fun `Should describe the row for screen readers`() {
        assertEquals("Food, £138.18, 16% of spending, down 31% on last month", mapper.map(slice).contentDescription)
    }

    @Test
    fun `Should give neighbouring ranks different colours`() {
        assertNotEquals(mapper.map(slice).colorArgb, mapper.map(slice.copy(colorIndex = 1)).colorArgb)
    }

    @Test
    fun `Should wrap the palette for many categories`() {
        assertEquals(mapper.map(slice).colorArgb, mapper.map(slice.copy(colorIndex = CategoryPalette.size)).colorArgb)
    }
}

class SpendingPaceUiMapperImplTest {

    private val mapper = SpendingPaceUiMapperImpl(amountFormatter, dateFormatter)

    private fun pace(
        difference: String?,
        comparisonDay: Int = 15,
        previous: List<BigDecimal>? = listOf(BigDecimal("50"), BigDecimal("100")),
        current: List<BigDecimal> = listOf(BigDecimal.ZERO, BigDecimal("50")),
    ) = SpendingPace(
        month = YearMonth.of(2026, 11),
        previousMonth = YearMonth.of(2026, 10),
        current = current,
        previous = previous,
        axisDays = 31,
        comparisonDay = comparisonDay,
        difference = difference?.let(::BigDecimal),
    )

    @Test
    fun `Should say how much less was spent by mid-month`() {
        assertEquals("£62.54 less than October by mid-month", mapper.map(pace("-62.54")).summary)
    }

    @Test
    fun `Should say how much more was spent by today`() {
        assertEquals("£3.00 more than October by day 9", mapper.map(pace("3.00", comparisonDay = 9)).summary)
    }

    @Test
    fun `Should say when the months are level`() {
        assertEquals("Level with October by mid-month", mapper.map(pace("0.00")).summary)
    }

    @Test
    fun `Should not compare without a previous month`() {
        assertEquals("Cumulative spending through the month", mapper.map(pace(null, previous = null)).summary)
    }

    @Test
    fun `Should drop the previous legend without a previous month`() {
        assertNull(mapper.map(pace(null, previous = null)).previousMonthLabel)
    }

    @Test
    fun `Should scale both lines to the higher total with headroom`() {
        assertEquals(50f / 108f, mapper.map(pace("0")).points.last(), 0.0001f)
    }

    @Test
    fun `Should draw a flat line when nothing was spent`() {
        val flat = pace(null, previous = null, current = listOf(BigDecimal.ZERO, BigDecimal.ZERO))

        assertEquals(listOf(0f, 0f), mapper.map(flat).points)
    }

    @Test
    fun `Should end the axis on the last day`() {
        assertEquals(listOf("1", "8", "15", "22", "31"), mapper.map(pace("0")).axisLabels)
    }
}

class TrendMonthUiMapperImplTest {

    private val mapper = TrendMonthUiMapperImpl(amountFormatter, dateFormatter)
    private val month = TrendMonth(
        MonthTotals(YearMonth.of(2026, 9), BigDecimal("100.00"), BigDecimal("150.40")),
        BigDecimal("0.5"),
        BigDecimal("0.75"),
        isSelected = true,
    )

    @Test
    fun `Should label an overspent month with a minus in whole pounds`() {
        assertEquals("-£50", mapper.map(month).netLabel)
    }

    @Test
    fun `Should abbreviate September to three letters`() {
        assertEquals("Sep", mapper.map(month).label)
    }

    @Test
    fun `Should key the column by year and month`() {
        assertEquals("2026-09", mapper.map(month).monthKey)
    }

    @Test
    fun `Should describe the column for screen readers`() {
        assertEquals(
            "September 2026: money in £100.00, money out £150.40, saved -£50.40",
            mapper.map(month).contentDescription,
        )
    }
}

class MerchantUiMapperImplTest {

    private val mapper = MerchantUiMapperImpl(amountFormatter)
    private val merchant = MerchantSpend("Tesco", BigDecimal("156.99"), 8, BigDecimal.ONE)

    @Test
    fun `Should pluralise several payments`() {
        assertEquals("8 payments", mapper.map(merchant).countLabel)
    }

    @Test
    fun `Should use the singular for one payment`() {
        assertEquals("1 payment", mapper.map(merchant.copy(paymentCount = 1)).countLabel)
    }

    @Test
    fun `Should badge the merchant with its initial`() {
        assertEquals("T", mapper.map(merchant).initial)
    }
}

class AnalyticsContentUiMapperImplTest {

    private val transactions = listOf(
        tx("pay", "2026-11-01", "1450.42", category = "Income"),
        tx("shop", "2026-11-02", "-847.23"),
        tx("last", "2026-10-02", "-1008.61"),
    )

    private fun report(month: YearMonth? = null, rows: Boolean = true): AnalyticsReport =
        reportUseCase()(analyticsData(if (rows) transactions else emptyList()), month)

    private fun content(report: AnalyticsReport = report()) = realContentMapper.map(report)

    @Test
    fun `Should label the month switcher`() {
        assertEquals("Nov 2026", content().monthLabel)
    }

    @Test
    fun `Should title the hero with the month`() {
        assertEquals("Saved in November", content().hero.title)
    }

    @Test
    fun `Should sign the saved amount`() {
        assertEquals("+£603.19", content().hero.formattedSaved)
    }

    @Test
    fun `Should show savings as a share of income`() {
        assertEquals("42% of income", content().hero.savingsRateLabel)
    }

    @Test
    fun `Should compare spending with last month`() {
        assertEquals("Spending ↓ 16% vs Oct", content().hero.changeLabel)
    }

    @Test
    fun `Should say there is no income rather than divide by zero`() {
        assertEquals("No income this month", content(report(YearMonth.of(2026, 10))).hero.savingsRateLabel)
    }

    @Test
    fun `Should hide the comparison on the oldest month`() {
        assertNull(content(report(YearMonth.of(2026, 6))).hero.changeLabel)
    }

    @Test
    fun `Should word the insight against the previous month`() {
        assertEquals("Shopping down 16% on October", content().insight?.title)
    }

    @Test
    fun `Should count the categories`() {
        assertEquals("1 category", content().donut.countLabel)
    }

    @Test
    fun `Should name the empty month in the donut`() {
        assertEquals("No spending in September", content(report(YearMonth.of(2026, 9))).donut.emptyMessage)
    }

    @Test
    fun `Should mark a report without transactions as empty`() {
        assertTrue(content(report(rows = false)).isEmpty)
    }

    @Test
    fun `Should map an empty report without merchants`() {
        assertTrue(content(report(rows = false)).merchants.isEmpty())
    }

    @Test
    fun `Should format the offline time`() {
        val offline = report().copy(offlineSince = Instant.parse("2026-11-30T08:05:00Z"))

        assertEquals("08:05", content(offline).offlineSyncTime)
    }
}
