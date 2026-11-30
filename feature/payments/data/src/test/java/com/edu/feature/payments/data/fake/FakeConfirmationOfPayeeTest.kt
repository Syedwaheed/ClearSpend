package com.edu.feature.payments.data.fake

import com.edu.feature.payments.data.repository.UnverifiedConfirmationOfPayee
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeConfirmationOfPayeeTest {

    private val fake = FakeConfirmationOfPayee()

    @Test
    fun `Should MATCH the demo account holder`() = runTest {
        assertEquals(PayeeCheckStatus.MATCH, fake.check("Mr John Smith", "040668", "00000000").status)
    }

    @Test
    fun `Should say who holds the account When it is a close match`() = runTest {
        val check = fake.check("John Smyth", "040668", "00000000")

        assertEquals(PayeeCheckStatus.CLOSE_MATCH to "Mr John Smith", check.status to check.registeredName)
    }

    @Test
    fun `Should be UNVERIFIED for a different name on the demo account`() = runTest {
        assertEquals(PayeeCheckStatus.UNVERIFIED, fake.check("Sarah Jones", "040668", "00000000").status)
    }

    @Test
    fun `Should be UNVERIFIED for any other account`() = runTest {
        assertEquals(PayeeCheckStatus.UNVERIFIED, fake.check("Mr John Smith", "040668", "12345678").status)
    }

    @Test
    fun `Should always be UNVERIFIED with the real sandbox service`() = runTest {
        assertEquals(PayeeCheckStatus.UNVERIFIED, UnverifiedConfirmationOfPayee().check("Mr John Smith", "040668", "00000000").status)
    }
}
