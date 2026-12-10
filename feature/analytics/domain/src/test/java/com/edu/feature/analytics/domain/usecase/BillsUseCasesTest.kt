package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.feature.analytics.domain.fixture.billsUseCase
import com.edu.feature.analytics.domain.fixture.clockAt
import com.edu.feature.analytics.domain.fixture.directDebit
import com.edu.feature.analytics.domain.fixture.money
import com.edu.feature.analytics.domain.fixture.standingOrder
import com.edu.feature.analytics.domain.model.MonthlyTotal
import com.edu.feature.analytics.domain.model.RecurringPayments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class NormaliseToMonthlyUseCaseTest {

    private val useCase = NormaliseToMonthlyUseCase()

    private fun monthly(amount: String, frequency: StandingOrderFrequency) = useCase(listOf(money(amount) to frequency)).amount

    @Test
    fun `Should turn weekly into 52 twelfths`() {
        assertEquals(money("43.33"), monthly("10.00", StandingOrderFrequency.WEEKLY))
    }

    @Test
    fun `Should turn fortnightly into 26 twelfths`() {
        assertEquals(money("21.67"), monthly("10.00", StandingOrderFrequency.FORTNIGHTLY))
    }

    @Test
    fun `Should turn four-weekly into 13 twelfths`() {
        assertEquals(money("10.83"), monthly("10.00", StandingOrderFrequency.FOUR_WEEKLY))
    }

    @Test
    fun `Should keep monthly as it is`() {
        assertEquals(money("10.00"), monthly("10.00", StandingOrderFrequency.MONTHLY))
    }

    @Test
    fun `Should spread quarterly over three months`() {
        assertEquals(money("10.00"), monthly("30.00", StandingOrderFrequency.QUARTERLY))
    }

    @Test
    fun `Should spread annual over twelve months`() {
        assertEquals(money("8.33"), monthly("100.00", StandingOrderFrequency.ANNUALLY))
    }

    @Test
    fun `Should round once for the whole list`() {
        val rows = List(3) { money("100.00") to StandingOrderFrequency.ANNUALLY }

        assertEquals(money("25.00"), useCase(rows).amount)
    }

    @Test
    fun `Should count an unknown cadence instead of guessing it`() {
        val total = useCase(listOf(money("5.00") to StandingOrderFrequency.OTHER, money("7.00") to StandingOrderFrequency.MONTHLY))

        assertEquals(MonthlyTotal(money("7.00"), 1), total)
    }

    @Test
    fun `Should be zero for an empty list`() {
        assertEquals(MonthlyTotal(money("0.00")), useCase(emptyList()))
    }
}

class GetBillsOverviewUseCaseTest {

    private val useCase = billsUseCase()

    private fun overview(
        directDebits: List<com.edu.core.domain.model.DirectDebit>? = emptyList(),
        standingOrders: List<com.edu.core.domain.model.StandingOrder>? = emptyList(),
    ) = useCase(RecurringPayments(directDebits, standingOrders))

    @Test
    fun `Should derive a direct debit's next date`() {
        val row = overview(listOf(directDebit("EDF", previous = "2026-11-10"))).directDebits!!.rows.single()

        assertEquals(LocalDate.of(2026, 12, 10), row.nextDate)
    }

    @Test
    fun `Should land on 29 February from 29 January in a leap year`() {
        val leap = billsUseCase(clockAt("2028-02-01T09:00:00Z"))

        val row = leap(RecurringPayments(listOf(directDebit("EDF", previous = "2028-01-29")), null)).directDebits!!.rows.single()

        assertEquals(LocalDate.of(2028, 2, 29), row.nextDate)
    }

    @Test
    fun `Should give an inactive debit no next date`() {
        val row = overview(listOf(directDebit("Old", status = DirectDebitStatus.INACTIVE))).directDebits!!.rows.single()

        assertNull(row.nextDate)
    }

    @Test
    fun `Should total only active direct debits`() {
        val summary = overview(
            listOf(
                directDebit("A", "24.50"),
                directDebit("B", "12.73"),
                directDebit("C", "99.00", status = DirectDebitStatus.INACTIVE),
                directDebit("D", "50.00", status = DirectDebitStatus.FAILURE_PENDING),
                directDebit("E", amount = null, previous = null),
            ),
        ).directDebits!!

        assertEquals(money("37.23"), summary.monthlyTotal.amount)
    }

    @Test
    fun `Should keep the bank's order`() {
        val summary = overview(listOf(directDebit("Z"), directDebit("A"))).directDebits!!

        assertEquals(listOf("Z", "A"), summary.rows.map { it.name })
    }

    @Test
    fun `Should normalise the standing order total by frequency`() {
        val summary = overview(
            standingOrders = listOf(
                standingOrder("Rent", "850.00"),
                standingOrder("Cleaner", "30.00", frequency = StandingOrderFrequency.WEEKLY),
            ),
        ).standingOrders!!

        assertEquals(money("980.00"), summary.monthlyTotal.amount)
    }

    @Test
    fun `Should roll a stale standing order to its next date`() {
        val row = overview(standingOrders = listOf(standingOrder("Rent", next = "2026-11-01"))).standingOrders!!.rows.single()

        assertEquals(LocalDate.of(2026, 12, 1), row.nextDate)
    }

    @Test
    fun `Should keep a failed tab as missing rather than empty`() {
        assertNull(overview(directDebits = null).directDebits)
    }
}
