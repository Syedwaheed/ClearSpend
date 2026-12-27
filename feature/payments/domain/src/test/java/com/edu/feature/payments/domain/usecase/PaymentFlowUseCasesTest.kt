package com.edu.feature.payments.domain.usecase

import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes
import app.cash.turbine.test
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.UserInfo
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.BalanceRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.repository.TrackedPaymentRepository
import com.edu.core.domain.repository.UserInfoRepository
import com.edu.core.domain.usecase.GetAccountsWithBalancesUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.domain.fixture.CLOCK
import com.edu.feature.payments.domain.fixture.account
import com.edu.feature.payments.domain.fixture.balance
import com.edu.feature.payments.domain.fixture.transfer
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider
import com.edu.feature.payments.domain.repository.PaymentsRepository
import com.edu.feature.payments.domain.repository.SavedPayeeRepository
import com.edu.core.domain.model.Wallet
import com.edu.core.domain.repository.WalletRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MapFailureReasonUseCaseTest {

    private val map = MapFailureReasonUseCase()

    @Test
    fun `Should map insufficient_funds`() = assertEquals(PaymentFailureKind.INSUFFICIENT_FUNDS, map("insufficient_funds"))

    @Test
    fun `Should map canceled`() = assertEquals(PaymentFailureKind.CANCELED, map("canceled"))

    @Test
    fun `Should map the prototype label canceled_by_user`() = assertEquals(PaymentFailureKind.CANCELED, map("canceled_by_user"))

    @Test
    fun `Should map invalid_account_details`() = assertEquals(PaymentFailureKind.INVALID_DETAILS, map("invalid_account_details"))

    @Test
    fun `Should map invalid_account_holder_name`() = assertEquals(PaymentFailureKind.INVALID_DETAILS, map("invalid_account_holder_name"))

    @Test
    fun `Should map provider_rejected to a bank decline`() = assertEquals(PaymentFailureKind.BANK_DECLINED, map("provider_rejected"))

    @Test
    fun `Should map blocked to a bank decline`() = assertEquals(PaymentFailureKind.BANK_DECLINED, map("blocked"))

    @Test
    fun `Should map an unknown reason to a bank decline`() = assertEquals(PaymentFailureKind.BANK_DECLINED, map("something_new"))

    @Test
    fun `Should map a missing reason to a bank decline`() = assertEquals(PaymentFailureKind.BANK_DECLINED, map(null))
}

class GetIdempotencyKeyUseCaseTest {

    private var generated = 0
    private val provider = object : IdempotencyKeyProvider {
        override fun generate(): String = "key-${++generated}"
    }
    private val getKey = GetIdempotencyKeyUseCase(provider)

    @Test
    fun `Should generate a key When there is none`() = assertEquals("key-1", getKey(null))

    @Test
    fun `Should reuse the existing key When retrying after a network failure`() = assertEquals("key-existing", getKey("key-existing"))

    @Test
    fun `Should not generate another key When one exists`() {
        getKey("key-existing")

        assertEquals(0, generated)
    }

    @Test
    fun `Should generate a key When the existing one is blank`() = assertEquals("key-1", getKey(" "))
}

class GetPayableAccountsUseCaseTest {

    private val walletRepository: WalletRepository = mockk()
    private val now = Instant.parse("2026-12-27T09:00:00Z")
    private val getPayable = GetPayableAccountsUseCase(walletRepository, Clock.fixed(now, ZoneOffset.UTC))

    private fun wallet(available: String = "1029.00", current: String = "1031.00") =
        Result.Success(Wallet("w1", BigDecimal(available), BigDecimal(current)))

    @Test
    fun `Should offer the wallet as the only account`() = runTest {
        coEvery { walletRepository.getWallet() } returns wallet()

        val result = getPayable() as Result.Success

        assertEquals(listOf("w1"), result.data.map { it.account.accountId })
    }

    @Test
    fun `Should carry the available balance of the wallet`() = runTest {
        coEvery { walletRepository.getWallet() } returns wallet(available = "1029.00")

        val result = getPayable() as Result.Success

        assertEquals(BigDecimal("1029.00"), result.data.single().balance?.available)
    }

    @Test
    fun `Should allow no overdraft on the wallet`() = runTest {
        coEvery { walletRepository.getWallet() } returns wallet()

        val result = getPayable() as Result.Success

        assertEquals(BigDecimal.ZERO, result.data.single().balance?.overdraft)
    }

    @Test
    fun `Should stamp the balance with the current time`() = runTest {
        coEvery { walletRepository.getWallet() } returns wallet()

        val result = getPayable() as Result.Success

        assertEquals(now, result.data.single().balance?.updateTimestamp)
    }

    @Test
    fun `Should pass a wallet error through`() = runTest {
        coEvery { walletRepository.getWallet() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), getPayable())
    }
}

class GetRecentPayeesUseCaseTest {

    private val transactions: TransactionRepository = mockk()
    private val saved: SavedPayeeRepository = mockk()
    private val getRecent = GetRecentPayeesUseCase(transactions, saved, CLOCK)

    private fun givenTransactions(vararg items: com.edu.core.domain.model.Transaction) {
        coEvery { transactions.getTransactions("acc-1", any(), any()) } returns Result.Success(items.toList())
    }

    @Test
    fun `Should derive payees from TRANSFER debits newest first`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        givenTransactions(
            transfer("Sarah", "2026-09-01T10:00:00Z"),
            transfer("John", "2026-09-10T10:00:00Z"),
        )

        assertEquals(listOf("John", "Sarah"), getRecent("acc-1").map { it.name })
    }

    @Test
    fun `Should ignore credits, pending items and other categories`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        givenTransactions(
            transfer("Credit", "2026-09-10T10:00:00Z", amount = "25.00"),
            transfer("Pending", "2026-09-10T10:00:00Z", pending = true),
            transfer("Tesco", "2026-09-10T10:00:00Z", category = TransactionCategory.PURCHASE),
            transfer("Mum", "2026-09-09T10:00:00Z"),
        )

        assertEquals(listOf("Mum"), getRecent("acc-1").map { it.name })
    }

    @Test
    fun `Should list each counterparty once`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        givenTransactions(
            transfer("Sarah", "2026-09-01T10:00:00Z"),
            transfer("sarah", "2026-09-05T10:00:00Z"),
        )

        assertEquals(1, getRecent("acc-1").size)
    }

    @Test
    fun `Should put saved payees first and keep their bank details`() = runTest {
        val savedPayee = Payee("Mum", "040668", "00000000", isSaved = true)
        coEvery { saved.getSavedPayees() } returns listOf(savedPayee)
        givenTransactions(transfer("John", "2026-09-10T10:00:00Z"), transfer("Mum", "2026-09-11T10:00:00Z"))

        assertEquals(listOf(savedPayee, Payee("John")), getRecent("acc-1"))
    }

    @Test
    fun `Should fall back to saved payees When transactions fail to load`() = runTest {
        coEvery { saved.getSavedPayees() } returns listOf(Payee("Mum", isSaved = true))
        coEvery { transactions.getTransactions(any(), any(), any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)

        assertEquals(listOf("Mum"), getRecent("acc-1").map { it.name })
    }

    @Test
    fun `Should fall back to the description When there is no merchant name`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        givenTransactions(transfer(null, "2026-09-10T10:00:00Z", description = "J SMITH"))

        assertEquals(listOf("J SMITH"), getRecent("acc-1").map { it.name })
    }

    @Test
    fun `Should return at most eight payees`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        givenTransactions(*(1..12).map { transfer("Payee $it", "2026-09-%02dT10:00:00Z".format(it)) }.toTypedArray())

        assertEquals(8, getRecent("acc-1").size)
    }

    @Test
    fun `Should look back 90 days`() = runTest {
        coEvery { saved.getSavedPayees() } returns emptyList()
        val from = slot<java.time.LocalDate>()
        coEvery { transactions.getTransactions("acc-1", capture(from), any()) } returns Result.Success(emptyList())

        getRecent("acc-1")

        assertEquals(java.time.LocalDate.of(2026, 6, 18), from.captured)
    }
}

class SubmitPaymentUseCaseTest {

    private val userInfo: UserInfoRepository = mockk()
    private val payments: PaymentsRepository = mockk()
    private val CLOCK = java.time.Clock.fixed(java.time.Instant.parse("2026-09-16T12:00:00Z"), java.time.ZoneOffset.UTC)
    private val tracked: TrackedPaymentRepository = mockk(relaxed = true)
    private val submit = SubmitPaymentUseCase(userInfo, payments, tracked, CLOCK)
    private val created = PaymentCreated("pay_1", "token", PaymentStatus.AUTHORIZATION_REQUIRED, true)
    private val command = SubmitPaymentCommand(BigDecimal("20.00"), " Mr John Smith ", "04-06-68", "00000000", " Rent June ")

    @Test
    fun `Should send the user's name and email with the request`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("Waheed Shah", listOf("w@example.com")))
        val request = slot<PaymentRequest>()
        coEvery { payments.createPayment(capture(request), "key-1") } returns Result.Success(created)

        submit(command, "key-1")

        assertEquals("Waheed Shah" to "w@example.com", request.captured.userName to request.captured.userEmail)
    }

    @Test
    fun `Should track the created payment for the background sync`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("Waheed Shah", listOf("w@example.com")))
        coEvery { payments.createPayment(any(), any()) } returns Result.Success(created)

        submit(command, "key-1")

        coVerify(exactly = 1) { tracked.track(match { it.paymentId == created.paymentId && it.amount == command.amount }) }
    }

    @Test
    fun `Should clean up the payee fields`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("Waheed Shah", listOf("w@example.com")))
        val request = slot<PaymentRequest>()
        coEvery { payments.createPayment(capture(request), any()) } returns Result.Success(created)

        submit(command, "key-1")

        assertEquals(listOf("Mr John Smith", "040668", "Rent June"), listOf(request.captured.beneficiaryName, request.captured.sortCode, request.captured.reference))
    }

    @Test
    fun `Should not create the payment When user info fails for another reason`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        val result = submit(command, "key-1")

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), result)
        coVerify(exactly = 0) { payments.createPayment(any(), any()) }
    }

    @Test
    fun `Should reject an incomplete profile When the email is missing`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("Waheed Shah"))

        val result = submit(command, "key-1")

        assertEquals(Result.Error(DataError.UserError.INCOMPLETE_PROFILE), result)
    }

    @Test
    fun `Should reject an incomplete profile When the name is blank`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("  ", listOf("w@example.com")))

        val result = submit(command, "key-1")

        assertEquals(Result.Error(DataError.UserError.INCOMPLETE_PROFILE), result)
    }

    @Test
    fun `Should not call the backend When the profile is incomplete`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("", emptyList()))

        submit(command, "key-1")

        coVerify(exactly = 0) { payments.createPayment(any(), any()) }
    }

    @Test
    fun `Should stop When the consent has expired`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)

        val result = submit(command, "key-1")

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), result)
        coVerify(exactly = 0) { payments.createPayment(any(), any()) }
    }

    @Test
    fun `Should pass the idempotency key to the repository`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Success(UserInfo("W", listOf("w@example.com")))
        coEvery { payments.createPayment(any(), "reused-key") } returns Result.Success(created)

        submit(command, "reused-key")

        coVerify { payments.createPayment(any(), "reused-key") }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ObservePaymentStatusUseCaseTest {

    private val payments: PaymentsRepository = mockk()

    private fun update(status: PaymentStatus, reason: String? = null) =
        Result.Success(PaymentStatusUpdate("pay_1", status, failureReason = reason))

    private fun observe() = ObservePaymentStatusUseCase(payments, pollIntervalMillis = 1_000, timeoutMillis = 10_000, maxConsecutiveErrors = 3)

    @Test
    fun `Should emit each new status and finish on EXECUTED`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returnsMany listOf(
            update(PaymentStatus.AUTHORIZATION_REQUIRED),
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.AUTHORIZED),
            update(PaymentStatus.EXECUTED),
        )

        observe()("pay_1").test {
            assertEquals(PaymentStatus.AUTHORIZATION_REQUIRED, (awaitItem() as Result.Success).data.status)
            assertEquals(PaymentStatus.AUTHORIZING, (awaitItem() as Result.Success).data.status)
            assertEquals(PaymentStatus.AUTHORIZED, (awaitItem() as Result.Success).data.status)
            assertEquals(PaymentStatus.EXECUTED, (awaitItem() as Result.Success).data.status)
            awaitComplete()
        }
    }

    @Test
    fun `Should not repeat a status that has not changed`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returnsMany listOf(
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.SETTLED),
        )

        observe()("pay_1").test {
            awaitItem()
            assertEquals(PaymentStatus.SETTLED, (awaitItem() as Result.Success).data.status)
            awaitComplete()
        }
    }

    @Test
    fun `Should finish with the failure reason When the payment fails`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returnsMany listOf(
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.FAILED, "insufficient_funds"),
        )

        observe()("pay_1").test {
            awaitItem()
            assertEquals("insufficient_funds", (awaitItem() as Result.Success).data.failureReason)
            awaitComplete()
        }
    }

    @Test
    fun `Should poll once per interval`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returnsMany listOf(
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.AUTHORIZING),
            update(PaymentStatus.EXECUTED),
        )

        observe()("pay_1").test {
            awaitItem()
            awaitItem()
            awaitComplete()
        }

        assertEquals(2_000L, currentTime)
    }

    @Test
    fun `Should survive a single failed poll`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returnsMany listOf(
            Result.Error(DataError.NetworkError.NO_INTERNET),
            update(PaymentStatus.EXECUTED),
        )

        observe()("pay_1").test {
            assertEquals(PaymentStatus.EXECUTED, (awaitItem() as Result.Success).data.status)
            awaitComplete()
        }
    }

    @Test
    fun `Should give up after three failed polls in a row`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returns Result.Error(DataError.NetworkError.NO_INTERNET)

        observe()("pay_1").test {
            assertEquals(Result.Error(DataError.NetworkError.NO_INTERNET), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `Should stop at once When the payment is not found`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returns Result.Error(DataError.NetworkError.NOT_FOUND)

        observe()("pay_1").test {
            assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), awaitItem())
            awaitComplete()
        }
        coVerify(exactly = 1) { payments.getPaymentStatus("pay_1") }
    }

    @Test
    fun `Should time out When the payment never finishes`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } returns update(PaymentStatus.AUTHORIZING)

        observe()("pay_1").test {
            awaitItem()
            assertEquals(Result.Error(DataError.NetworkError.REQUEST_TIMEOUT), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `Should count request time against the polling budget`() = runTest {
        coEvery { payments.getPaymentStatus("pay_1") } coAnswers {
            delay(4_000)
            update(PaymentStatus.AUTHORIZING)
        }

        observe()("pay_1").test(timeout = 1.minutes) {
            awaitItem()
            awaitItem()
            awaitComplete()
        }

        assertEquals(10_000L, currentTime)
    }
}
