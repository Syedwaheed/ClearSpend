package com.edu.feature.payments.data.repository

import com.edu.core.domain.model.Wallet
import com.edu.core.domain.model.WalletTransaction
import com.edu.core.domain.repository.WalletRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.domain.util.map
import com.edu.feature.payments.data.mapper.WalletMapper
import com.edu.feature.payments.data.remote.WalletApi
import java.time.Instant

class WalletRepositoryImpl(
    private val api: WalletApi,
    private val mapper: WalletMapper,
) : WalletRepository {

    override suspend fun getWallet(): Result<Wallet, DataError> = api.getWallet().map(mapper::toDomain)

    /** Follows `next_cursor` (at most [MAX_PAGES] pages) and returns the entries newest first. */
    override suspend fun getTransactions(from: Instant, to: Instant): Result<List<WalletTransaction>, DataError> {
        val all = mutableListOf<WalletTransaction>()
        var cursor: String? = null
        repeat(MAX_PAGES) {
            when (val page = api.getTransactions(from.toString(), to.toString(), cursor)) {
                is Result.Error -> return page
                is Result.Success -> {
                    all += page.data.items.map(mapper::toDomain)
                    cursor = page.data.nextCursor
                    if (cursor == null) return Result.Success(all.sortedByDescending { it.occurredAt })
                }
            }
        }
        return Result.Success(all.sortedByDescending { it.occurredAt })
    }

    private companion object {
        const val MAX_PAGES = 10
    }
}
