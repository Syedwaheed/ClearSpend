package com.edu.core.domain.usecase

import com.edu.core.domain.model.StandingOrderFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GetNextPaymentDateUseCaseTest {

    private val useCase = GetNextPaymentDateUseCase()

    private fun date(value: String) = LocalDate.parse(value)

    @Test
    fun `Should add one month to a direct debit's previous payment`() {
        assertEquals(date("2026-12-17"), useCase.forDirectDebit(date("2026-11-17"), today = date("2026-11-30")))
    }

    @Test
    fun `Should keep a direct debit due today`() {
        assertEquals(date("2026-11-30"), useCase.forDirectDebit(date("2026-10-30"), today = date("2026-11-30")))
    }

    @Test
    fun `Should clamp a January month-end to 29 February in a leap year`() {
        assertEquals(date("2028-02-29"), useCase.forDirectDebit(date("2028-01-31"), today = date("2028-02-01")))
    }

    @Test
    fun `Should clamp a January month-end to 28 February outside a leap year`() {
        assertEquals(date("2027-02-28"), useCase.forDirectDebit(date("2027-01-31"), today = date("2027-02-01")))
    }

    @Test
    fun `Should return to the 31st after rolling through February`() {
        assertEquals(date("2028-03-31"), useCase.forDirectDebit(date("2028-01-31"), today = date("2028-03-05")))
    }

    @Test
    fun `Should leave a future standing order date alone`() {
        assertEquals(
            date("2026-12-19"),
            useCase.forStandingOrder(date("2026-12-19"), StandingOrderFrequency.MONTHLY, today = date("2026-11-30")),
        )
    }

    @Test
    fun `Should roll a stale fortnightly order by two weeks`() {
        assertEquals(
            date("2026-12-01"),
            useCase.forStandingOrder(date("2026-11-17"), StandingOrderFrequency.FORTNIGHTLY, today = date("2026-11-30")),
        )
    }

    @Test
    fun `Should roll a stale four-weekly order by four weeks`() {
        assertEquals(
            date("2026-12-01"),
            useCase.forStandingOrder(date("2026-11-03"), StandingOrderFrequency.FOUR_WEEKLY, today = date("2026-11-30")),
        )
    }

    @Test
    fun `Should roll a stale quarterly order by three months`() {
        assertEquals(
            date("2027-02-15"),
            useCase.forStandingOrder(date("2026-08-15"), StandingOrderFrequency.QUARTERLY, today = date("2026-11-30")),
        )
    }

    @Test
    fun `Should clamp a leap-day annual order`() {
        assertEquals(
            date("2029-02-28"),
            useCase.forStandingOrder(date("2028-02-29"), StandingOrderFrequency.ANNUALLY, today = date("2028-03-01")),
        )
    }

    @Test
    fun `Should give no date for a stale order with an unknown cadence`() {
        assertNull(useCase.forStandingOrder(date("2026-01-01"), StandingOrderFrequency.OTHER, today = date("2026-11-30")))
    }
}
