package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.AmountStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ValidateAmountUseCaseTest {

    private val validate = ValidateAmountUseCase()
    private val available = BigDecimal("44.01")
    private val overdraft = BigDecimal("100.00")

    @Test
    fun `Should be OK When amount is below available`() {
        assertEquals(AmountStatus.OK, validate("20", available, overdraft).status)
    }

    @Test
    fun `Should be OK When amount equals available`() {
        assertEquals(AmountStatus.OK, validate("44.01", available, overdraft).status)
    }

    @Test
    fun `Should be OVERDRAFT When amount dips into the overdraft`() {
        assertEquals(AmountStatus.OVERDRAFT, validate("80", available, overdraft).status)
    }

    @Test
    fun `Should report how far into the overdraft the amount goes`() {
        assertEquals(BigDecimal("35.99"), validate("80", available, overdraft).overdraftUsed)
    }

    @Test
    fun `Should be OVERDRAFT When amount equals available plus overdraft`() {
        assertEquals(AmountStatus.OVERDRAFT, validate("144.01", available, overdraft).status)
    }

    @Test
    fun `Should be OVER_LIMIT When amount exceeds available plus overdraft`() {
        assertEquals(AmountStatus.OVER_LIMIT, validate("200", available, overdraft).status)
    }

    @Test
    fun `Should report how far over the limit the amount is`() {
        assertEquals(BigDecimal("55.99"), validate("200", available, overdraft).overLimitBy)
    }

    @Test
    fun `Should be INVALID When the input is empty`() {
        assertEquals(AmountStatus.INVALID, validate("", available, overdraft).status)
    }

    @Test
    fun `Should be INVALID When the amount is zero`() {
        assertEquals(AmountStatus.INVALID, validate("0.00", available, overdraft).status)
    }

    @Test
    fun `Should be INVALID When the input is not a number`() {
        assertEquals(AmountStatus.INVALID, validate("1.2.3", available, overdraft).status)
    }

    @Test
    fun `Should count the whole amount as overdraft When the account is already overdrawn`() {
        assertEquals(BigDecimal("10"), validate("10", BigDecimal("-5.00"), overdraft).overdraftUsed)
    }

    @Test
    fun `Should only allow continuing When OK or OVERDRAFT`() {
        assertTrue(validate("80", available, overdraft).canContinue)
        assertFalse(validate("200", available, overdraft).canContinue)
    }
}

class SanitiseAmountInputUseCaseTest {

    private val sanitise = SanitiseAmountInputUseCase()

    @Test
    fun `Should keep a plain whole number`() = assertEquals("20", sanitise("20"))

    @Test
    fun `Should drop letters and symbols`() = assertEquals("12.5", sanitise("£1a2.5"))

    @Test
    fun `Should limit to two decimal places`() = assertEquals("1.23", sanitise("1.2345"))

    @Test
    fun `Should accept a comma as the decimal point`() = assertEquals("3.5", sanitise("3,5"))

    @Test
    fun `Should ignore a second decimal point`() = assertEquals("1.23", sanitise("1.2.3"))

    @Test
    fun `Should strip leading zeros`() = assertEquals("7", sanitise("007"))

    @Test
    fun `Should keep a zero before the decimal point`() = assertEquals("0.5", sanitise("0.5"))

    @Test
    fun `Should add a zero When the input starts with a decimal point`() = assertEquals("0.5", sanitise(".5"))

    @Test
    fun `Should limit the whole part to seven digits`() = assertEquals("1234567", sanitise("123456789"))

    @Test
    fun `Should return empty When there is no digit`() = assertEquals("", sanitise("abc"))
}
