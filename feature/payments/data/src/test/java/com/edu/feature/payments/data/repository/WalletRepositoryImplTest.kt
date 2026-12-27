package com.edu.feature.payments.data.repository

import com.edu.core.domain.model.WalletTransactionDirection
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.mapper.WalletMapper
import com.edu.feature.payments.data.remote.WalletApi
import com.edu.feature.payments.data.remote.dto.WalletDto
import com.edu.feature.payments.data.remote.dto.WalletTransactionDto
import com.edu.feature.payments.data.remote.dto.WalletTransactionsDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class WalletRepositoryImplTest {

    private class FakeWalletApi(
        private val pages: Map<String?, Result<WalletTransactionsDto, DataError.NetworkError>> = emptyMap(),
        private val wallet: Result<WalletDto, DataError.NetworkError> = Result.Success(WalletDto("w", "GBP", 100, 200)),
    ) : WalletApi {
        val cursors = mutableListOf<String?>()
        override suspend fun getWallet() = wallet
        override suspend fun getTransactions(from: String, to: String, cursor: String?): Result<WalletTransactionsDto, DataError.NetworkError> {
            cursors += cursor
            return pages.getValue(cursor)
        }
    }

    private fun tx(id: String, settledAt: String, direction: String = "credit") =
        WalletTransactionDto(id, "external_payment", direction, "GBP", 100, "settled", null, settledAt)

    private fun page(next: String?, vararg items: WalletTransactionDto) =
        Result.Success(WalletTransactionsDto(items.toList(), next))

    private val from = Instant.parse("2026-12-01T00:00:00Z")
    private val to = Instant.parse("2026-12-26T00:00:00Z")

    private fun repo(api: WalletApi) = WalletRepositoryImpl(api, WalletMapper())

    @Test
    fun `Should return the wallet in pounds`() = runTest {
        val result = repo(FakeWalletApi()).getWallet()

        assertEquals(BigDecimal("1.00"), (result as Result.Success).data.available)
    }

    @Test
    fun `Should pass a wallet error through`() = runTest {
        val api = FakeWalletApi(wallet = Result.Error(DataError.NetworkError.SERVER_ERROR))

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), repo(api).getWallet())
    }

    @Test
    fun `Should follow the cursor until there is none`() = runTest {
        val api = FakeWalletApi(mapOf(null to page("c1", tx("a", "2026-12-02T00:00:00Z")), "c1" to page(null, tx("b", "2026-12-03T00:00:00Z"))))

        repo(api).getTransactions(from, to)

        assertEquals(listOf(null, "c1"), api.cursors)
    }

    @Test
    fun `Should return entries from every page newest first`() = runTest {
        val api = FakeWalletApi(mapOf(null to page("c1", tx("a", "2026-12-02T00:00:00Z")), "c1" to page(null, tx("b", "2026-12-03T00:00:00Z"))))

        val result = repo(api).getTransactions(from, to)

        assertEquals(listOf("b", "a"), (result as Result.Success).data.map { it.transactionId })
    }

    @Test
    fun `Should keep the direction of each entry`() = runTest {
        val api = FakeWalletApi(mapOf(null to page(null, tx("a", "2026-12-02T00:00:00Z", direction = "debit"))))

        val result = repo(api).getTransactions(from, to)

        assertEquals(WalletTransactionDirection.DEBIT, (result as Result.Success).data.single().direction)
    }

    @Test
    fun `Should stop with the error when a later page fails`() = runTest {
        val api = FakeWalletApi(mapOf(null to page("c1", tx("a", "2026-12-02T00:00:00Z")), "c1" to Result.Error(DataError.NetworkError.NO_INTERNET)))

        assertEquals(Result.Error(DataError.NetworkError.NO_INTERNET), repo(api).getTransactions(from, to))
    }

    @Test
    fun `Should stop after ten pages when the cursor never ends`() = runTest {
        val api = FakeWalletApi(mapOf(null to page("loop", tx("a", "2026-12-02T00:00:00Z")), "loop" to page("loop", tx("b", "2026-12-03T00:00:00Z"))))

        repo(api).getTransactions(from, to)

        assertEquals(10, api.cursors.size)
    }
}
