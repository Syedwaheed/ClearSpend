package com.edu.feature.payments.data

import com.edu.core.domain.model.PaymentOutcome
import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.repository.PaymentStatusLookupImpl
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.repository.PaymentsRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentStatusLookupImplTest {

    private val repository: PaymentsRepository = mockk()
    private val lookup = PaymentStatusLookupImpl(repository)

    private suspend fun outcomeOf(status: PaymentStatus): PaymentOutcome {
        coEvery { repository.getPaymentStatus("p") } returns Result.Success(mockk { every { this@mockk.status } returns status })
        return (lookup.getOutcome("p") as Result.Success).data
    }

    @Test
    fun `Should treat executed as sent`() = runTest {
        assertEquals(PaymentOutcome.SENT, outcomeOf(PaymentStatus.EXECUTED))
    }

    @Test
    fun `Should treat settled as sent`() = runTest {
        assertEquals(PaymentOutcome.SENT, outcomeOf(PaymentStatus.SETTLED))
    }

    @Test
    fun `Should report a failed payment`() = runTest {
        assertEquals(PaymentOutcome.FAILED, outcomeOf(PaymentStatus.FAILED))
    }

    @Test
    fun `Should treat authorized as still in progress`() = runTest {
        assertEquals(PaymentOutcome.IN_PROGRESS, outcomeOf(PaymentStatus.AUTHORIZED))
    }
}
