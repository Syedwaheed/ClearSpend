package com.edu.feature.payments.data.fake

import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.remote.dto.BeneficiaryDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import com.edu.feature.payments.data.remote.dto.PaymentUserDto
import com.edu.feature.payments.domain.model.SimulatedOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakePaymentsApiTest {

    private var next = 0
    private val api = FakePaymentsApi(idGenerator = { "pay_${++next}" })

    private val body = CreatePaymentRequestDto(
        amountInMinor = 2000,
        currency = "GBP",
        reference = "Rent",
        beneficiary = BeneficiaryDto(
            accountHolderName = "Mr John Smith",
            sortCode = "040668",
            accountNumber = "00000000",
        ),
        user = PaymentUserDto(name = "W"),
    )

    private suspend fun create(key: String = "key-1") =
        (api.createPayment(body, key) as Result.Success).data

    private suspend fun poll(id: String, times: Int): List<PaymentDto> =
        List(times) { (api.getPayment(id) as Result.Success).data }

    @Test
    fun `Should be a simulator that needs no external authorisation`() {
        assertEquals(true to false, api.isAvailable to api.requiresExternalAuthorisation)
    }

    @Test
    fun `Should create a payment that starts at authorization_required`() = runTest {
        assertEquals("authorization_required", create().status)
    }

    @Test
    fun `Should walk through the v3 statuses and execute`() = runTest {
        val id = create().id

        assertEquals(listOf("authorizing", "authorizing", "authorized", "executed"), poll(id, 4).map { it.status })
    }

    @Test
    fun `Should fail with insufficient_funds When forced`() = runTest {
        api.simulate(SimulatedOutcome.INSUFFICIENT_FUNDS)
        val id = create().id

        val failed = poll(id, 2).last()

        assertEquals(listOf("failed", "authorization_required", "insufficient_funds"), listOf(failed.status, failed.failureStage, failed.failureReason))
    }

    @Test
    fun `Should fail with canceled When forced`() = runTest {
        api.simulate(SimulatedOutcome.CANCELED)
        val failed = poll(create().id, 2).last()

        assertEquals(listOf("authorizing", "canceled"), listOf(failed.failureStage, failed.failureReason))
    }

    @Test
    fun `Should fail with invalid_account_details When forced`() = runTest {
        api.simulate(SimulatedOutcome.INVALID_ACCOUNT_DETAILS)
        val failed = poll(create().id, 2).last()

        assertEquals(listOf("authorization_required", "invalid_account_details"), listOf(failed.failureStage, failed.failureReason))
    }

    @Test
    fun `Should fail with provider_rejected When forced`() = runTest {
        api.simulate(SimulatedOutcome.PROVIDER_REJECTED)
        val failed = poll(create().id, 2).last()

        assertEquals(listOf("authorized", "provider_rejected"), listOf(failed.failureStage, failed.failureReason))
    }

    @Test
    fun `Should succeed again When the forced outcome is cleared`() = runTest {
        api.simulate(SimulatedOutcome.CANCELED)
        api.simulate(null)

        assertEquals("executed", poll(create().id, 4).last().status)
    }

    @Test
    fun `Should apply the outcome chosen when the payment was created`() = runTest {
        val id = create().id
        api.simulate(SimulatedOutcome.CANCELED)

        assertEquals("executed", poll(id, 4).last().status)
    }

    @Test
    fun `Should return the same payment for the same idempotency key`() = runTest {
        val first = create("same-key")
        val second = create("same-key")

        assertEquals(first.id, second.id)
    }

    @Test
    fun `Should create a new payment for a new idempotency key`() = runTest {
        assertNotEquals(create("key-1").id, create("key-2").id)
    }

    @Test
    fun `Should carry on as a successful payment When it was created before a restart`() = runTest {
        assertEquals("executed", poll("pay_from_before_restart", 4).last().status)
    }

    @Test
    fun `Should never fail a payment When nothing is forced`() = runTest {
        assertFalse(poll(create().id, 6).any { it.status == "failed" })
    }
}
