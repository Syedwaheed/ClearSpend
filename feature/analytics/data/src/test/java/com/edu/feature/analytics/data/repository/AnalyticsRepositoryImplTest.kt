package com.edu.feature.analytics.data.repository

import com.edu.core.domain.cache.CacheOnly
import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.Provider
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.DirectDebitRepository
import com.edu.core.domain.repository.StandingOrderRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.RecurringPayments
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class AnalyticsRepositoryImplTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private val accountRepository: AccountRepository = mockk()
    private val transactionRepository: TransactionRepository = mockk()
    private val directDebitRepository: DirectDebitRepository = mockk()
    private val standingOrderRepository: StandingOrderRepository = mockk()
    private val syncStatus: SyncStatusStorage = mockk()
    private val clock = MutableClock(Instant.parse("2026-11-30T12:00:00Z"))

    private val repository = AnalyticsRepositoryImpl(
        accountRepository, transactionRepository, directDebitRepository, standingOrderRepository, syncStatus, clock,
    )

    private val today = LocalDate.of(2026, 11, 30)
    private val from = LocalDate.of(2026, 5, 30)

    private fun account(id: String) =
        Account(id, AccountType.TRANSACTION, id, provider = Provider("p", "Bank"), accountNumber = AccountNumber())

    private fun transaction(id: String, accountId: String, at: String = "2026-11-02T10:00:00Z") = Transaction(
        transactionId = id,
        accountId = accountId,
        timestamp = Instant.parse(at),
        description = "fixture",
        amount = BigDecimal("-1.00"),
        transactionType = TransactionType.DEBIT,
        transactionCategory = TransactionCategory.PURCHASE,
    )

    private val debit = DirectDebit("dd", "a", "EDF", DirectDebitStatus.ACTIVE, BigDecimal("1.00"), null)

    @Before
    fun setUp() {
        coEvery { accountRepository.getAccounts() } returns Result.Success(listOf(account("a"), account("b")))
        coEvery { transactionRepository.getTransactions("a", any(), any()) } returns
            Result.Success(listOf(transaction("1", "a")))
        coEvery { transactionRepository.getTransactions("b", any(), any()) } returns
            Result.Success(listOf(transaction("2", "b", "2026-11-03T10:00:00Z")))
        coEvery { directDebitRepository.getDirectDebits("a") } returns Result.Success(listOf(debit))
        coEvery { directDebitRepository.getDirectDebits("b") } returns Result.Success(emptyList())
        coEvery { standingOrderRepository.getStandingOrders(any()) } returns Result.Success(emptyList())
        coEvery { syncStatus.getOfflineSince() } returns null
    }

    private suspend fun data(forceRefresh: Boolean = true): AnalyticsData =
        (repository.getAnalyticsData(forceRefresh) as Result.Success).data

    private suspend fun recurring(): RecurringPayments =
        (repository.getRecurringPayments() as Result.Success).data

    @Test
    fun `Should fetch from six months before today`() = runTest {
        data()

        coVerify { transactionRepository.getTransactions("a", from, today) }
    }

    @Test
    fun `Should merge every account's transactions newest first`() = runTest {
        assertEquals(listOf("2", "1"), data().transactions.map { it.transactionId })
    }

    @Test
    fun `Should fetch direct debits with the history`() = runTest {
        assertEquals(listOf(debit), data().recurring.directDebits)
    }

    @Test
    fun `Should fetch standing orders with the history`() = runTest {
        data()

        coVerify { standingOrderRepository.getStandingOrders("b") }
    }

    @Test
    fun `Should fetch only once while the snapshot is current`() = runTest {
        data()
        data(forceRefresh = false)

        coVerify(exactly = 1) { transactionRepository.getTransactions("a", any(), any()) }
    }

    @Test
    fun `Should fetch again when forced`() = runTest {
        data()
        data()

        coVerify(exactly = 2) { transactionRepository.getTransactions("a", any(), any()) }
    }

    @Test
    fun `Should fetch again once the day has changed`() = runTest {
        data()
        clock.now = Instant.parse("2026-12-01T00:05:00Z")

        assertEquals(LocalDate.of(2026, 12, 1), data(forceRefresh = false).to)
    }

    @Test
    fun `Should fetch again after sign out cleared the snapshot`() = runTest {
        data(forceRefresh = false)

        repository.clear()
        data(forceRefresh = false)

        coVerify(exactly = 2) { accountRepository.getAccounts() }
    }

    @Test
    fun `Should not keep a cache only read as the session snapshot`() = runTest {
        withContext(CacheOnly()) { data(forceRefresh = true) }

        data(forceRefresh = false)

        coVerify(exactly = 2) { accountRepository.getAccounts() }
    }

    @Test
    fun `Should drop the snapshot when a refresh fails`() = runTest {
        data()
        coEvery { accountRepository.getAccounts() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)
        repository.getAnalyticsData(forceRefresh = true)

        assertEquals(
            Result.Error(DataError.NetworkError.UNAUTHORIZED),
            repository.getAnalyticsData(forceRefresh = false),
        )
    }

    @Test
    fun `Should fail with UNAUTHORIZED when one account's transactions return 401`() = runTest {
        coEvery { transactionRepository.getTransactions("b", any(), any()) } returns
            Result.Error(DataError.NetworkError.UNAUTHORIZED)

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), repository.getAnalyticsData(true))
    }

    @Test
    fun `Should fail with UNAUTHORIZED when a standing order call returns 401`() = runTest {
        coEvery { standingOrderRepository.getStandingOrders("b") } returns
            Result.Error(DataError.NetworkError.UNAUTHORIZED)

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), repository.getAnalyticsData(true))
    }

    @Test
    fun `Should flag totals as incomplete when one account fails`() = runTest {
        coEvery { transactionRepository.getTransactions("b", any(), any()) } returns
            Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertTrue(data().isIncomplete)
    }

    @Test
    fun `Should fail when every account's transactions fail`() = runTest {
        coEvery { transactionRepository.getTransactions(any(), any(), any()) } returns
            Result.Error(DataError.NetworkError.NO_INTERNET)

        assertEquals(Result.Error(DataError.NetworkError.NO_INTERNET), repository.getAnalyticsData(true))
    }

    @Test
    fun `Should keep the history when direct debits fail everywhere`() = runTest {
        coEvery { directDebitRepository.getDirectDebits(any()) } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertNull(data().recurring.directDebits)
    }

    @Test
    fun `Should carry the offline time`() = runTest {
        val since = Instant.parse("2026-11-29T08:00:00Z")
        coEvery { syncStatus.getOfflineSince() } returns since

        assertEquals(since, data().offlineSince)
    }

    @Test
    fun `Should not read transactions for Bills`() = runTest {
        recurring()

        coVerify(exactly = 0) { transactionRepository.getTransactions(any(), any(), any()) }
    }

    @Test
    fun `Should mark a failed Bills tab as missing`() = runTest {
        coEvery { standingOrderRepository.getStandingOrders(any()) } returns
            Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertNull(recurring().standingOrders)
    }

    @Test
    fun `Should flag Bills as incomplete when one account's direct debits fail`() = runTest {
        coEvery { directDebitRepository.getDirectDebits("b") } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertTrue(recurring().isIncomplete)
    }

    @Test
    fun `Should fail Bills when both lists fail`() = runTest {
        coEvery { directDebitRepository.getDirectDebits(any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        coEvery { standingOrderRepository.getStandingOrders(any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)

        assertEquals(Result.Error(DataError.NetworkError.NO_INTERNET), repository.getRecurringPayments())
    }

    @Test
    fun `Should fail Bills when accounts fail`() = runTest {
        coEvery { accountRepository.getAccounts() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), repository.getRecurringPayments())
    }
}
