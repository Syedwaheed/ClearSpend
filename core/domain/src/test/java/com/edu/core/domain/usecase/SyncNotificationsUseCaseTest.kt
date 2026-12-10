package com.edu.core.domain.usecase

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.model.NotificationType
import com.edu.core.domain.model.PaymentOutcome
import com.edu.core.domain.model.TrackedPayment
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.BalanceRepository
import com.edu.core.domain.repository.DirectDebitRepository
import com.edu.core.domain.repository.NotificationRepository
import com.edu.core.domain.repository.PaymentStatusLookup
import com.edu.core.domain.repository.StandingOrderRepository
import com.edu.core.domain.repository.TrackedPaymentRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.storage.NotificationPreferencesStorage
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class SyncNotificationsUseCaseTest {

    private val now = Instant.parse("2026-09-16T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private val accounts: AccountRepository = mockk()
    private val balances: BalanceRepository = mockk()
    private val transactions: TransactionRepository = mockk()
    private val directDebits: DirectDebitRepository = mockk()
    private val standingOrders: StandingOrderRepository = mockk()
    private val notifications: NotificationRepository = mockk(relaxUnitFun = true)
    private val tracked: TrackedPaymentRepository = mockk(relaxUnitFun = true)
    private val lookup: PaymentStatusLookup = mockk()
    private val preferences: NotificationPreferencesStorage = mockk()
    private val recorded = mutableListOf<AppNotification>()

    private val sync = SyncNotificationsUseCase(
        accounts, balances, transactions, directDebits, standingOrders, notifications, tracked, lookup,
        preferences, GetNextPaymentDateUseCase(), clock,
    )

    @Before
    fun setUp() {
        every { preferences.observe() } returns flowOf(NotificationPreferences(largeTransactionAlerts = true))
        val account: Account = mockk { every { accountId } returns "a1" }
        coEvery { accounts.getAccounts() } returns Result.Success(listOf(account))
        coEvery { balances.getBalance("a1") } returns Result.Error(DataError.NetworkError.SERVER_ERROR)
        coEvery { transactions.getTransactions("a1", any(), any()) } returns Result.Success(emptyList())
        coEvery { directDebits.getDirectDebits("a1") } returns Result.Success(emptyList())
        coEvery { standingOrders.getStandingOrders("a1") } returns Result.Success(emptyList())
        coEvery { notifications.hasBaseline("a1") } returns true
        coEvery { notifications.record(any()) } answers {
            val items = firstArg<List<AppNotification>>()
            recorded += items
            Result.Success(items.filterNot { it.isHidden })
        }
        coEvery { tracked.getTracked() } returns emptyList()
    }

    private fun transaction(
        id: String,
        amount: String,
        type: TransactionType = TransactionType.DEBIT,
        pending: Boolean = false,
    ): Transaction = mockk {
        every { transactionId } returns id
        every { this@mockk.amount } returns BigDecimal(amount)
        every { transactionType } returns type
        every { isPending } returns pending
        every { merchantName } returns "Shop"
        every { description } returns "SHOP LTD"
        every { timestamp } returns now.minusSeconds(60)
    }

    private fun givenTransactions(vararg items: Transaction) {
        coEvery { transactions.getTransactions("a1", any(), any()) } returns Result.Success(items.toList())
    }

    private suspend fun visible(): List<NotificationType> =
        (sync() as Result.Success).data.map { it.type }

    @Test
    fun `Should notify a debit above the threshold`() = runTest {
        givenTransactions(transaction("t1", "-500.01"))

        assertEquals(listOf(NotificationType.LARGE_DEBIT), visible())
    }

    @Test
    fun `Should not notify a debit equal to the threshold`() = runTest {
        givenTransactions(transaction("t1", "-500.00"))

        assertEquals(emptyList<NotificationType>(), visible())
    }

    @Test
    fun `Should notify a credit received`() = runTest {
        givenTransactions(transaction("t1", "20.00", TransactionType.CREDIT))

        assertEquals(listOf(NotificationType.CREDIT_RECEIVED), visible())
    }

    @Test
    fun `Should stay silent On the first sync of an account`() = runTest {
        coEvery { notifications.hasBaseline("a1") } returns false
        givenTransactions(transaction("t1", "20.00", TransactionType.CREDIT))

        assertEquals(emptyList<NotificationType>(), visible())
    }

    @Test
    fun `Should save the baseline After the first sync`() = runTest {
        coEvery { notifications.hasBaseline("a1") } returns false

        sync()

        coVerify(exactly = 1) { notifications.saveBaseline("a1") }
    }

    @Test
    fun `Should not save the baseline When transactions cannot be fetched`() = runTest {
        coEvery { notifications.hasBaseline("a1") } returns false
        coEvery { transactions.getTransactions("a1", any(), any()) } returns
            Result.Error(DataError.NetworkError.NO_INTERNET)

        sync()

        coVerify(exactly = 0) { notifications.saveBaseline(any()) }
    }

    @Test
    fun `Should leave pending transactions out`() = runTest {
        givenTransactions(transaction("t1", "-900", pending = true))

        sync()

        assertEquals(emptyList<AppNotification>(), recorded)
    }

    @Test
    fun `Should remember but hide a large debit When that toggle is off`() = runTest {
        every { preferences.observe() } returns flowOf(NotificationPreferences(largeTransactionAlerts = false))
        givenTransactions(transaction("t1", "-900"))

        sync()

        assertEquals(listOf("txn:t1" to true), recorded.map { it.id to it.isHidden })
    }

    private fun directDebit(previous: String, status: DirectDebitStatus = DirectDebitStatus.ACTIVE): DirectDebit =
        mockk {
            every { directDebitId } returns "d1"
            every { this@mockk.status } returns status
            every { name } returns "Energy"
            every { previousPaymentTimestamp } returns Instant.parse(previous)
            every { previousPaymentAmount } returns BigDecimal("24.50")
        }

    @Test
    fun `Should notify a direct debit due tomorrow`() = runTest {
        coEvery { directDebits.getDirectDebits("a1") } returns Result.Success(listOf(directDebit("2026-08-17T09:00:00Z")))

        assertEquals(listOf(NotificationType.DIRECT_DEBIT_DUE), visible())
    }

    @Test
    fun `Should ignore a cancelled direct debit`() = runTest {
        coEvery { directDebits.getDirectDebits("a1") } returns Result.Success(
            listOf(directDebit("2026-08-17T09:00:00Z", DirectDebitStatus.entries.first { it != DirectDebitStatus.ACTIVE })),
        )

        assertEquals(emptyList<NotificationType>(), visible())
    }

    private fun givenTracked(outcome: Result<PaymentOutcome, DataError>, createdAt: Instant = now) {
        coEvery { tracked.getTracked() } returns listOf(TrackedPayment("p1", BigDecimal("50"), "John", createdAt))
        coEvery { lookup.getOutcome("p1") } returns outcome
    }

    @Test
    fun `Should notify a sent payment`() = runTest {
        givenTracked(Result.Success(PaymentOutcome.SENT))

        assertEquals(listOf(NotificationType.PAYMENT_SENT), visible())
    }

    @Test
    fun `Should stop tracking a payment With a final status`() = runTest {
        givenTracked(Result.Success(PaymentOutcome.FAILED))

        sync()

        coVerify(exactly = 1) { tracked.stopTracking("p1") }
    }

    @Test
    fun `Should keep tracking a payment still in progress`() = runTest {
        givenTracked(Result.Success(PaymentOutcome.IN_PROGRESS))

        sync()

        coVerify(exactly = 0) { tracked.stopTracking(any()) }
    }

    @Test
    fun `Should give up on a payment After three days`() = runTest {
        givenTracked(Result.Success(PaymentOutcome.IN_PROGRESS), createdAt = now.minusSeconds(4 * 86_400))

        sync()

        coVerify(exactly = 1) { tracked.stopTracking("p1") }
    }

    @Test
    fun `Should fail with UNAUTHORIZED When the consent is gone`() = runTest {
        coEvery { transactions.getTransactions("a1", any(), any()) } returns
            Result.Error(DataError.NetworkError.UNAUTHORIZED)

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), sync())
    }
}
