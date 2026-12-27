package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.remote.dto.WalletDto
import com.edu.feature.payments.data.remote.dto.WalletTransactionsDto

/** The wallet seam: reads the merchant account balance and ledger from the ClearSpend backend. */
interface WalletApi {
    suspend fun getWallet(): Result<WalletDto, DataError.NetworkError>

    /** [from] and [to] are ISO-8601 instants no more than 31 days apart. */
    suspend fun getTransactions(from: String, to: String, cursor: String?): Result<WalletTransactionsDto, DataError.NetworkError>
}
