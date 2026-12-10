package com.edu.clearspend.settings

import com.edu.clearspend.settings.mapper.ProfileUiMapperImpl
import com.edu.clearspend.settings.mapper.ThresholdUiMapperImpl
import com.edu.core.domain.model.Profile
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import com.edu.core.presentation.ui.formatter.DateFormatterImpl
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

class ProfileUiMapperImplTest {

    private val clock = Clock.fixed(Instant.parse("2026-09-16T12:00:00Z"), ZoneOffset.UTC)
    private val syncTime = object : SyncTimeUiMapper {
        override fun map(domain: Instant) = "14:32"
    }
    private val mapper = ProfileUiMapperImpl(DateFormatterImpl(Locale.UK, clock), syncTime, Locale.UK)

    private val profile = Profile("jane Doe", "j@x.test", listOf("Mock"), LocalDate.of(2025, 1, 5), null)

    @Test
    fun `Should capitalise the initial`() {
        assertEquals("J", mapper.map(profile).initial)
    }

    @Test
    fun `Should show member since as month and year`() {
        assertEquals("Jan 2025", mapper.map(profile).memberSince)
    }

    @Test
    fun `Should leave the bank count unknown When accounts failed`() {
        assertNull(mapper.map(profile.copy(connectedBanks = null)).connectedBankCount)
    }

    @Test
    fun `Should have no initial Without a name`() {
        assertEquals("", mapper.map(profile.copy(fullName = null)).initial)
    }

    @Test
    fun `Should format a threshold in pounds`() {
        assertEquals("£1,000.00", ThresholdUiMapperImpl(AmountFormatterImpl(Locale.UK)).map(BigDecimal("1000")).label)
    }
}
