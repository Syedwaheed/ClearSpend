package com.edu.feature.payments.data.repository

import com.edu.core.database.dao.SavedPayeeDao
import com.edu.core.database.entity.SavedPayeeEntity
import com.edu.feature.payments.domain.model.Payee
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class SavedPayeeRepositoryImplTest {

    private val dao: SavedPayeeDao = mockk(relaxed = true)
    private val clock = Clock.fixed(Instant.parse("2026-09-16T12:00:00Z"), ZoneOffset.UTC)
    private val repository = SavedPayeeRepositoryImpl(dao, clock)

    @Test
    fun `Should map saved entities to payees`() = runTest {
        every { dao.observeSavedPayees() } returns flowOf(listOf(SavedPayeeEntity(1, "Mum", "040668", "00000000", null, 5L)))

        assertEquals(listOf(Payee("Mum", "040668", "00000000", isSaved = true)), repository.getSavedPayees())
    }

    @Test
    fun `Should store a new payee with the digits only sort code and the clock time`() = runTest {
        coEvery { dao.findByBankDetails("040668", "00000000") } returns null
        val saved = slot<SavedPayeeEntity>()
        coEvery { dao.insert(capture(saved)) } returns 1L

        repository.savePayee(Payee(" Mum ", "04-06-68", "00000000"))

        assertEquals(
            listOf("Mum", "040668", "00000000", clock.millis()),
            listOf(saved.captured.accountHolderName, saved.captured.sortCode, saved.captured.accountNumber, saved.captured.createdAtEpochMillis),
        )
    }

    @Test
    fun `Should not save the same bank details twice`() = runTest {
        coEvery { dao.findByBankDetails("040668", "00000000") } returns SavedPayeeEntity(1, "Mum", "040668", "00000000", null, 5L)

        repository.savePayee(Payee("Mum", "04-06-68", "00000000"))

        coVerify(exactly = 0) { dao.insert(any()) }
    }

    @Test
    fun `Should not save a payee without bank details`() = runTest {
        repository.savePayee(Payee("John"))

        coVerify(exactly = 0) { dao.insert(any()) }
    }
}
