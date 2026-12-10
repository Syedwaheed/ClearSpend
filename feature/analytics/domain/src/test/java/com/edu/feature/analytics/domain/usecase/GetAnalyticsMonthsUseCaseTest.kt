package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.fixture.FROM
import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.TODAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class GetAnalyticsMonthsUseCaseTest {

    private val useCase = GetAnalyticsMonthsUseCase()
    private val june = YearMonth.of(2026, 6)

    @Test
    fun `Should offer the current month and the five before it`() {
        assertEquals((6..11).map { YearMonth.of(2026, it) }, useCase(FROM, TODAY, null).months)
    }

    @Test
    fun `Should select the current month by default`() {
        assertEquals(NOVEMBER, useCase(FROM, TODAY, null).selected)
    }

    @Test
    fun `Should clamp a month older than the range to the oldest`() {
        assertEquals(june, useCase(FROM, TODAY, YearMonth.of(2025, 1)).selected)
    }

    @Test
    fun `Should clamp a future month to the current one`() {
        assertEquals(NOVEMBER, useCase(FROM, TODAY, YearMonth.of(2027, 1)).selected)
    }

    @Test
    fun `Should not go earlier than the oldest month`() {
        assertNull(useCase(FROM, TODAY, june).earlier)
    }

    @Test
    fun `Should not go later than the current month`() {
        assertNull(useCase(FROM, TODAY, NOVEMBER).later)
    }

    @Test
    fun `Should not compare the oldest month with a partly fetched one`() {
        // The fetch starts on 30 May, so May is not a whole month.
        assertFalse(useCase(FROM, TODAY, june).hasPreviousData)
    }

    @Test
    fun `Should compare the oldest month when the fetch starts on the 1st`() {
        val today = LocalDate.of(2026, 12, 1)

        assertTrue(useCase(today.minusMonths(6), today, YearMonth.of(2026, 7)).hasPreviousData)
    }

    @Test
    fun `Should cross the year boundary`() {
        val today = LocalDate.of(2027, 2, 10)

        assertEquals(YearMonth.of(2026, 9), useCase(today.minusMonths(6), today, null).months.first())
    }
}
