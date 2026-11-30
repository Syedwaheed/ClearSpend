package com.edu.feature.payments.domain.usecase

import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.util.Result
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.repository.SavedPayeeRepository
import java.time.Clock
import java.time.LocalDate

/**
 * Recent payees (DESIGN_SPEC §5): the user's saved payees first, then the
 * distinct counterparties of TRANSFER debits in the last 90 days, newest
 * first. A failed transactions call just means no derived payees.
 */
class GetRecentPayeesUseCase(
    private val transactionRepository: TransactionRepository,
    private val savedPayeeRepository: SavedPayeeRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(accountId: String): List<Payee> {
        val saved = savedPayeeRepository.getSavedPayees()
        val today = LocalDate.now(clock)
        val transfers = when (val result = transactionRepository.getTransactions(accountId, today.minusDays(LOOKBACK_DAYS), today)) {
            is Result.Success -> result.data
            is Result.Error -> emptyList()
        }
        val derived = transfers
            .filter { it.transactionType == TransactionType.DEBIT && it.transactionCategory == TransactionCategory.TRANSFER && !it.isPending }
            .sortedByDescending { it.timestamp }
            .mapNotNull { (it.merchantName ?: it.description).trim().takeIf(String::isNotEmpty) }
            .map { Payee(name = it) }
        val savedNames = saved.map { it.name.lowercase() }.toSet()
        return (saved + derived.filter { it.name.lowercase() !in savedNames })
            .distinctBy { it.name.lowercase() }
            .take(MAX_PAYEES)
    }

    private companion object {
        const val LOOKBACK_DAYS = 90L
        const val MAX_PAYEES = 8
    }
}
