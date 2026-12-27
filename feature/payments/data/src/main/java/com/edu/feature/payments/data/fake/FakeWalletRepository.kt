package com.edu.feature.payments.data.fake

import com.edu.core.domain.model.Wallet
import com.edu.core.domain.model.WalletTransaction
import com.edu.core.domain.repository.WalletRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import java.math.BigDecimal
import java.time.Instant

/**
 * Debug-build wallet for when no backend API key is configured (bound in :app together with
 * [FakePaymentsApi]), so Send Money still has an account to pay from.
 */
class FakeWalletRepository(
    private val balance: BigDecimal = BigDecimal("500.00"),
) : WalletRepository {

    override suspend fun getWallet(): Result<Wallet, DataError> =
        Result.Success(Wallet(walletId = "fake-wallet", available = balance, current = balance))

    override suspend fun getTransactions(from: Instant, to: Instant): Result<List<WalletTransaction>, DataError> =
        Result.Success(emptyList())
}
