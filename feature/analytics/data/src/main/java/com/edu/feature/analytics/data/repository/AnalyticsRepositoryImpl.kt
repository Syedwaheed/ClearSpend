package com.edu.feature.analytics.data.repository

import com.edu.core.domain.cache.isCacheOnlyRead
import com.edu.core.domain.cache.trackingCacheUse
import com.edu.core.domain.model.Account
import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.DirectDebitRepository
import com.edu.core.domain.repository.StandingOrderRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.storage.UserDataCache
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.RecurringPayments
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate

/**
 * Analytics' view of the shared `core:domain` repositories, whose
 * implementations are network-first with a Room cache: everything fetched here
 * is cached there, and is what an offline load falls back to.
 *
 * Failure policy: accounts failing fails the load; a 401 anywhere fails it
 * with UNAUTHORIZED (→ Connect Bank); if every account's transactions fail the
 * first error is returned; if only some fail the rest is returned and flagged
 * incomplete. Direct debits and standing orders never fail the 6-month fetch.
 */
class AnalyticsRepositoryImpl(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val directDebitRepository: DirectDebitRepository,
    private val standingOrderRepository: StandingOrderRepository,
    private val syncStatus: SyncStatusStorage,
    private val clock: Clock,
) : AnalyticsRepository, UserDataCache {

    private val mutex = Mutex()
    private var snapshot: AnalyticsData? = null

    override suspend fun getAnalyticsData(forceRefresh: Boolean): Result<AnalyticsData, DataError> = mutex.withLock {
        val today = LocalDate.now(clock)
        if (!forceRefresh) {
            // A snapshot from an earlier day no longer covers "today − 6 months → today".
            snapshot?.takeIf { it.to == today }?.let { return@withLock Result.Success(it) }
        }
        // Dropped first, so a failed refresh (or an expired consent) leaves nothing behind.
        snapshot = null
        val cacheOnly = isCacheOnlyRead()
        trackingCacheUse { fetch(today) }
            // A cache-only first paint is not the session's snapshot.
            .also { result -> if (result is Result.Success && !cacheOnly) snapshot = result.data }
    }

    override suspend fun clear() = mutex.withLock { snapshot = null }

    override suspend fun getRecurringPayments(): Result<RecurringPayments, DataError> = trackingCacheUse { loadRecurringPayments() }

    private suspend fun loadRecurringPayments(): Result<RecurringPayments, DataError> {
        val accounts = when (val result = accountRepository.getAccounts()) {
            is Result.Success -> result.data
            is Result.Error -> return result
        }
        val loaded = loadRecurring(accounts)
        loaded.unauthorized()?.let { return it }
        val payments = loaded.payments()
        if (payments.directDebits == null && payments.standingOrders == null) {
            return Result.Error(loaded.firstError() ?: DataError.NetworkError.UNKNOWN)
        }
        return Result.Success(payments.copy(offlineSince = syncStatus.getOfflineSince()))
    }

    private suspend fun fetch(today: LocalDate): Result<AnalyticsData, DataError> {
        val accounts = when (val result = accountRepository.getAccounts()) {
            is Result.Success -> result.data
            is Result.Error -> return result
        }
        val from = today.minusMonths(HISTORY_MONTHS)

        val (transactionResults, recurring) = coroutineScope {
            val transactions = accounts.map { account ->
                async { transactionRepository.getTransactions(account.accountId, from, today) }
            }
            val recurring = async { loadRecurring(accounts) }
            transactions.awaitAll() to recurring.await()
        }

        if (transactionResults.any { it.isUnauthorized() }) return Result.Error(DataError.NetworkError.UNAUTHORIZED)
        recurring.unauthorized()?.let { return it }

        val failures = transactionResults.filterIsInstance<Result.Error<DataError>>()
        if (failures.isNotEmpty() && failures.size == transactionResults.size) return failures.first()

        val offlineSince = syncStatus.getOfflineSince()
        return Result.Success(
            AnalyticsData(
                from = from,
                to = today,
                transactions = transactionResults.successes()
                    .flatten()
                    .distinctBy { it.accountId to it.transactionId }
                    .sortedByDescending { it.timestamp },
                recurring = recurring.payments().copy(offlineSince = offlineSince),
                isIncomplete = failures.isNotEmpty(),
                offlineSince = offlineSince,
            ),
        )
    }

    private class RecurringResults<D, S>(
        val directDebits: List<Result<List<D>, DataError>>,
        val standingOrders: List<Result<List<S>, DataError>>,
    )

    private suspend fun loadRecurring(accounts: List<Account>) = coroutineScope {
        val directDebits = accounts.map { async { directDebitRepository.getDirectDebits(it.accountId) } }
        val standingOrders = accounts.map { async { standingOrderRepository.getStandingOrders(it.accountId) } }
        RecurringResults(directDebits.awaitAll(), standingOrders.awaitAll())
    }

    private fun <D, S> RecurringResults<D, S>.all(): List<Result<*, DataError>> = directDebits + standingOrders

    private fun <D, S> RecurringResults<D, S>.unauthorized(): Result.Error<DataError>? =
        if (all().any { it.isUnauthorized() }) Result.Error(DataError.NetworkError.UNAUTHORIZED) else null

    private fun <D, S> RecurringResults<D, S>.firstError(): DataError? =
        all().filterIsInstance<Result.Error<DataError>>().firstOrNull()?.error

    private fun RecurringResults<DirectDebit, StandingOrder>.payments(): RecurringPayments {
        val debits = directDebits.merged()
        val orders = standingOrders.merged()
        val someFailed = debits != null && directDebits.any { it is Result.Error } ||
            orders != null && standingOrders.any { it is Result.Error }
        return RecurringPayments(directDebits = debits, standingOrders = orders, isIncomplete = someFailed)
    }

    /** Every account's rows; null when there were calls and none succeeded. */
    private fun <T> List<Result<List<T>, DataError>>.merged(): List<T>? =
        if (isNotEmpty() && all { it is Result.Error }) null else successes().flatten()

    private fun <T> List<Result<T, DataError>>.successes(): List<T> = filterIsInstance<Result.Success<T>>().map { it.data }

    private fun Result<*, DataError>.isUnauthorized(): Boolean =
        this is Result.Error && error == DataError.NetworkError.UNAUTHORIZED

    companion object {
        const val HISTORY_MONTHS = 6L
    }
}
