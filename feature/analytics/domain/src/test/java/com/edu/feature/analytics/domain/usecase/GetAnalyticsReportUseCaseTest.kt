package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.OCTOBER
import com.edu.feature.analytics.domain.fixture.analyticsData
import com.edu.feature.analytics.domain.fixture.credit
import com.edu.feature.analytics.domain.fixture.debit
import com.edu.feature.analytics.domain.fixture.money
import com.edu.feature.analytics.domain.fixture.reportUseCase
import com.edu.feature.analytics.domain.model.CategoryInsight
import com.edu.feature.analytics.domain.model.PercentChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetAnalyticsReportUseCaseTest {

    private val useCase = reportUseCase()
    private val data = analyticsData(
        listOf(
            credit("1000.00", "2026-11-01"),
            debit("300.00", "2026-11-02", category = "Shopping"),
            debit("400.00", "2026-10-02", category = "Shopping"),
        ),
    )

    @Test
    fun `Should report the current month by default`() {
        assertEquals(NOVEMBER, useCase(data, null).months.selected)
    }

    @Test
    fun `Should derive the selected month's savings`() {
        assertEquals(money("700.00"), useCase(data, NOVEMBER).savings.saved)
    }

    @Test
    fun `Should compare spending with the month before the selected one`() {
        assertEquals(PercentChange.Of(-25), useCase(data, NOVEMBER).spendingChange)
    }

    @Test
    fun `Should re-derive every value for another month`() {
        assertEquals(money("400.00"), useCase(data, OCTOBER).categories.single().amount)
    }

    @Test
    fun `Should name the biggest change as the insight`() {
        val insight = useCase(data, NOVEMBER).insight

        assertEquals(CategoryInsight.BiggestChange("Shopping", -25, money("300.00")), insight)
    }

    @Test
    fun `Should be empty without any transaction`() {
        assertTrue(useCase(analyticsData(emptyList()), null).isEmpty)
    }

    @Test
    fun `Should have no insight for an empty month`() {
        assertNull(useCase(analyticsData(emptyList()), null).insight)
    }

    @Test
    fun `Should carry the incomplete flag through`() {
        assertTrue(useCase(analyticsData(emptyList(), isIncomplete = true), null).isIncomplete)
    }
}
