package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NormaliseSortCodeUseCaseTest {

    private val normalise = NormaliseSortCodeUseCase()

    @Test
    fun `Should add dashes to six digits`() = assertEquals("04-06-68", normalise("040668"))

    @Test
    fun `Should add a dash after each completed pair`() = assertEquals("04-06", normalise("0406"))

    @Test
    fun `Should not leave a trailing dash`() = assertEquals("04", normalise("04-"))

    @Test
    fun `Should ignore characters that are not digits`() = assertEquals("12-34-56", normalise("1a2-3b4-56"))

    @Test
    fun `Should cap at six digits`() = assertEquals("12-34-56", normalise("1234567890"))
}

class ValidatePayeeDetailsUseCaseTest {

    private val validate = ValidatePayeeDetailsUseCase()

    @Test
    fun `Should accept a complete payee`() {
        assertTrue(validate("Mr John Smith", "04-06-68", "00000000", "Rent June").isValid)
    }

    @Test
    fun `Should accept a sort code without dashes`() {
        assertTrue(validate("Mr John Smith", "040668", "00000000", "Rent").sortCodeValid)
    }

    @Test
    fun `Should reject a short sort code`() {
        assertFalse(validate("Mr John Smith", "04-06", "00000000", "Rent").sortCodeValid)
    }

    @Test
    fun `Should reject a sort code with letters`() {
        assertFalse(validate("Mr John Smith", "04-06-6a", "00000000", "Rent").sortCodeValid)
    }

    @Test
    fun `Should reject a seven digit account number`() {
        assertFalse(validate("Mr John Smith", "04-06-68", "0000000", "Rent").accountNumberValid)
    }

    @Test
    fun `Should reject an account number with letters`() {
        assertFalse(validate("Mr John Smith", "04-06-68", "0000000a", "Rent").accountNumberValid)
    }

    @Test
    fun `Should reject a blank name`() {
        assertFalse(validate("  ", "04-06-68", "00000000", "Rent").nameValid)
    }

    @Test
    fun `Should reject a blank reference`() {
        assertFalse(validate("Mr John Smith", "04-06-68", "00000000", " ").referenceValid)
    }

    @Test
    fun `Should reject a reference longer than 18 characters`() {
        assertFalse(validate("Mr John Smith", "04-06-68", "00000000", "a".repeat(19)).referenceValid)
    }

    @Test
    fun `Should allow checking the payee without a reference`() {
        assertTrue(validate("Mr John Smith", "04-06-68", "00000000", "").canCheckPayee)
    }
}

class GetBankForSortCodeUseCaseTest {

    private val lookup = GetBankForSortCodeUseCase()

    @Test
    fun `Should find a bank by its exact sort code`() = assertEquals("Monzo", lookup("04-00-04"))

    @Test
    fun `Should find a bank by prefix`() = assertEquals("Barclays", lookup("20-12-34"))

    @Test
    fun `Should prefer an exact entry over the prefix`() = assertEquals("Starling Bank", lookup("608371"))

    @Test
    fun `Should return null for an unknown sort code`() = assertNull(lookup("99-99-99"))

    @Test
    fun `Should return null for an incomplete sort code`() = assertNull(lookup("20-12"))
}

class CheckPayeeUseCaseTest {

    private val cop: ConfirmationOfPayee = mockk()
    private val check = CheckPayeeUseCase(ValidatePayeeDetailsUseCase(), cop)

    @Test
    fun `Should return what the confirmation service says When details are valid`() = runTest {
        coEvery { cop.check("Mr John Smith", "040668", "00000000") } returns PayeeCheck(PayeeCheckStatus.MATCH, "Mr John Smith")

        assertEquals(PayeeCheckStatus.MATCH, check("Mr John Smith", "04-06-68", "00000000").status)
    }

    @Test
    fun `Should be UNVERIFIED without asking the service When details are incomplete`() = runTest {
        val result = check("Mr John Smith", "04-06", "00000000")

        assertEquals(PayeeCheckStatus.UNVERIFIED, result.status)
        coVerify(exactly = 0) { cop.check(any(), any(), any()) }
    }
}

class MatchPayeeNameUseCaseTest {

    private val match = MatchPayeeNameUseCase()

    @Test
    fun `Should MATCH an identical name`() = assertEquals(PayeeCheckStatus.MATCH, match("Mr John Smith", "Mr John Smith"))

    @Test
    fun `Should MATCH ignoring case and title`() = assertEquals(PayeeCheckStatus.MATCH, match("john smith", "Mr John Smith"))

    @Test
    fun `Should CLOSE_MATCH a one letter typo`() = assertEquals(PayeeCheckStatus.CLOSE_MATCH, match("John Smyth", "Mr John Smith"))

    @Test
    fun `Should be UNVERIFIED for a different name`() = assertEquals(PayeeCheckStatus.UNVERIFIED, match("Sarah Jones", "Mr John Smith"))

    @Test
    fun `Should be UNVERIFIED for a blank name`() = assertEquals(PayeeCheckStatus.UNVERIFIED, match("", "Mr John Smith"))
}

class NormaliseAccountNumberUseCaseTest {

    private val normalise = NormaliseAccountNumberUseCase()

    @Test
    fun `Should keep digits`() = assertEquals("12345678", normalise("12345678"))

    @Test
    fun `Should drop letters and spaces`() = assertEquals("1234", normalise("12 a34"))

    @Test
    fun `Should cap at eight digits`() = assertEquals("12345678", normalise("123456789012"))
}
