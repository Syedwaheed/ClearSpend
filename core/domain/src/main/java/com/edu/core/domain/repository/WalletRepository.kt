package com.edu.core.domain.repository

import com.edu.core.domain.model.Wallet
import com.edu.core.domain.model.WalletTransaction
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import java.time.Instant

/** The wallet held on the ClearSpend backend. Shared by dashboard, payments and transactions. */
interface WalletRepository {
    suspend fun getWallet(): Result<Wallet, DataError>

    /** Every entry in the range, newest first. The backend allows at most 31 days per request. */
    suspend fun getTransactions(from: Instant, to: Instant): Result<List<WalletTransaction>, DataError>
}
