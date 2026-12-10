package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.fixture.CLOCK
import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.OCTOBER
import com.edu.feature.analytics.domain.fixture.clockAt
import com.edu.feature.analytics.domain.fixture.credit
import com.edu.feature.analytics.domain.fixture.debit
import com.edu.feature.analytics.domain.fixture.money
import com.edu.feature.analytics.domain.model.MonthTotals
import com.edu.feature.analytics.domain.model.PercentChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId

class GetMonthTotalsUseCaseTest {

    private val useCase = GetMonthTotalsUseCase(CLOCK)

    @Test
    fun `Should sum credits as money in`() {
        val totals = useCase(listOf(credit("1000.00", "2026-11-01"), credit("450.42", "2026-11-20")), NOVEMBER)

        assertEquals(money("1450.42"), totals.moneyIn)
    }

    @Test
    fun `Should sum negative debits as positive money out`() {
        val totals = useCase(listOf(debit("40.10", "2026-11-02"), debit("9.90", "2026-11-03")), NOVEMBER)

        assertEquals(money("50.00"), totals.moneyOut)
    }

    @Test
    fun `Should keep the first and last instants of a month and drop its neighbours`() {
        val totals = useCase(
            listOf(
                debit("1.00", "2026-10-31T23:59:59Z"),
                debit("2.00", "2026-11-01T00:00:00Z"),
                debit("4.00", "2026-11-30T23:59:59Z"),
                debit("8.00", "2026-12-01T00:00:00Z"),
            ),
            NOVEMBER,
        )

        assertEquals(money("6.00"), totals.moneyOut)
    }

    @Test
    fun `Should place a transaction by the local date in British summer time`() {
        val london = GetMonthTotalsUseCase(clockAt("2026-11-30T12:00:00Z", ZoneId.of("Europe/London")))

        val totals = london(listOf(debit("5.00", "2026-06-30T23:30:00Z")), YearMonth.of(2026, 7))

        assertEquals(money("5.00"), totals.moneyOut)
    }

    @Test
    fun `Should count 29 February in a leap year`() {
        val totals = useCase(listOf(debit("3.00", "2028-02-29")), YearMonth.of(2028, 2))

        assertEquals(money("3.00"), totals.moneyOut)
    }

    @Test
    fun `Should ignore pending transactions`() {
        val totals = useCase(listOf(debit("5.00", "2026-11-02", pending = true)), NOVEMBER)

        assertEquals(money("0"), totals.moneyOut)
    }

    @Test
    fun `Should be zero for an empty month`() {
        assertEquals(MonthTotals(OCTOBER, money("0"), money("0")), useCase(emptyList(), OCTOBER))
    }
}

class GetSavingsUseCaseTest {

    private val useCase = GetSavingsUseCase()

    private fun totals(moneyIn: String, moneyOut: String) = MonthTotals(NOVEMBER, money(moneyIn), money(moneyOut))

    @Test
    fun `Should subtract money out from money in`() {
        assertEquals(money("603.19"), useCase(totals("1450.42", "847.23")).saved)
    }

    @Test
    fun `Should express savings as a whole percent of income`() {
        assertEquals(42, useCase(totals("1450.42", "847.23")).percentOfIncome)
    }

    @Test
    fun `Should give a negative percent when overspending`() {
        assertEquals(-50, useCase(totals("100.00", "150.00")).percentOfIncome)
    }

    @Test
    fun `Should give no percent without income`() {
        assertNull(useCase(totals("0", "150.00")).percentOfIncome)
    }
}

class GetCashFlowBarsUseCaseTest {

    private val useCase = GetCashFlowBarsUseCase()

    private fun bars(moneyIn: String, moneyOut: String) = useCase(MonthTotals(NOVEMBER, money(moneyIn), money(moneyOut)))

    @Test
    fun `Should fill the larger bar`() {
        assertEquals(money("1.0000"), bars("200", "50").inRatio)
    }

    @Test
    fun `Should scale the smaller bar to the larger`() {
        assertEquals(money("0.2500"), bars("200", "50").outRatio)
    }

    @Test
    fun `Should leave both bars empty for an empty month`() {
        assertEquals(money("0"), bars("0", "0").inRatio)
    }
}

class GetSpendingChangeUseCaseTest {

    private val useCase = GetSpendingChangeUseCase()

    private fun totals(out: String) = MonthTotals(NOVEMBER, money("0"), money(out))

    @Test
    fun `Should report a fall as a negative percent`() {
        assertEquals(PercentChange.Of(-16), useCase(totals("84"), totals("100"), hasPreviousData = true))
    }

    @Test
    fun `Should not divide by an empty previous month`() {
        assertEquals(PercentChange.FromNothing, useCase(totals("84"), totals("0"), hasPreviousData = true))
    }

    @Test
    fun `Should be unavailable without the previous month`() {
        assertEquals(PercentChange.Unavailable, useCase(totals("84"), totals("100"), hasPreviousData = false))
    }
}
