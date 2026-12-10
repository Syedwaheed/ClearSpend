package com.edu.core.data.repository

import com.edu.core.database.dao.TrackedPaymentDao
import com.edu.core.database.entity.TrackedPaymentEntity
import com.edu.core.domain.model.TrackedPayment
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class TrackedPaymentRepositoryImplTest {

    private val dao: TrackedPaymentDao = mockk()
    private val repository = TrackedPaymentRepositoryImpl(dao)

    @Test
    fun `Should map tracked rows to domain`() = runTest {
        coEvery { dao.getAll() } returns listOf(TrackedPaymentEntity("p1", "50.00", "John", 1000L))

        assertEquals(
            listOf(TrackedPayment("p1", BigDecimal("50.00"), "John", Instant.ofEpochMilli(1000L))),
            repository.getTracked(),
        )
    }

    @Test
    fun `Should not fail the caller When the row cannot be written`() = runTest {
        coEvery { dao.upsert(any()) } throws IllegalStateException("disk full")

        repository.track(TrackedPayment("p1", BigDecimal.ONE, "John", Instant.EPOCH))
    }
}
