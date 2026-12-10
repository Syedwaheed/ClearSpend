package com.edu.core.domain.usecase

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.model.NotificationType
import com.edu.core.domain.model.PaymentOutcome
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
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

/**
 * One background sync (DESIGN_SPEC §4 · 22): refreshes balances, transactions
 * and recurring payments (which also refreshes the Room cache), and records a
 * notification for each new event. Returns the newly visible ones.
 *
 * "New" means an id not recorded before. The first sync of an account records
 * its recent history silently, so connecting a bank does not flood the list.
 */
class SyncNotificationsUseCase(
    private val accountRepository: AccountRepository,
    private val balanceRepository: BalanceRepository,
    private val transactionRepository: TransactionRepository,
    private val directDebitRepository: DirectDebitRepository,
    private val standingOrderRepository: StandingOrderRepository,
    private val notificationRepository: NotificationRepository,
    private val trackedPaymentRepository: TrackedPaymentRepository,
    private val paymentStatusLookup: PaymentStatusLookup,
    private val preferencesStorage: NotificationPreferencesStorage,
    private val getNextPaymentDate: GetNextPaymentDateUseCase,
    private val clock: Clock,
) {

    suspend operator fun invoke(): Result<List<AppNotification>, DataError> {
        val preferences = preferencesStorage.observe().first()
        val created = mutableListOf<AppNotification>()

        // Payments first: they do not depend on the bank consent.
        syncPayments(preferences, created)

        val accounts = when (val result = accountRepository.getAccounts()) {
            is Result.Success -> result.data
            is Result.Error -> return result
        }
        for (account in accounts) {
            syncAccount(account, preferences, created)?.let { return Result.Error(it) }
        }
        return Result.Success(created)
    }

    /** Returns UNAUTHORIZED when the consent is gone; other failures just skip that part. */
    private suspend fun syncAccount(
        account: Account,
        preferences: NotificationPreferences,
        created: MutableList<AppNotification>,
    ): DataError? {
        val today = LocalDate.now(clock)
        val id = account.accountId

        val balance = balanceRepository.getBalance(id)
        if (balance.isUnauthorized()) return DataError.NetworkError.UNAUTHORIZED

        val transactions = transactionRepository.getTransactions(id, today.minusDays(LOOKBACK_DAYS), today)
        if (transactions.isUnauthorized()) return DataError.NetworkError.UNAUTHORIZED
        if (transactions is Result.Success) {
            val hasBaseline = notificationRepository.hasBaseline(id)
            val candidates = transactions.data
                .filter { !it.isPending }
                .map { it.toNotification(preferences, silent = !hasBaseline) }
            val recorded = notificationRepository.record(candidates)
            if (recorded is Result.Success) {
                created += recorded.data
                if (!hasBaseline) notificationRepository.saveBaseline(id)
            }
        }

        val directDebits = directDebitRepository.getDirectDebits(id)
        val standingOrders = standingOrderRepository.getStandingOrders(id)
        if (directDebits.isUnauthorized() || standingOrders.isUnauthorized()) return DataError.NetworkError.UNAUTHORIZED

        val tomorrow = today.plusDays(1)
        val due = mutableListOf<AppNotification>()
        (directDebits as? Result.Success)?.data.orEmpty()
            .filter { it.status == DirectDebitStatus.ACTIVE }
            .forEach { debit ->
                val previous = debit.previousPaymentTimestamp?.atZone(clock.zone)?.toLocalDate() ?: return@forEach
                val amount = debit.previousPaymentAmount ?: return@forEach
                if (getNextPaymentDate.forDirectDebit(previous, today) != tomorrow) return@forEach
                due += AppNotification(
                    id = "dd:${debit.directDebitId}:$tomorrow",
                    type = NotificationType.DIRECT_DEBIT_DUE,
                    occurredAt = clock.instant(),
                    amount = amount.abs(),
                    counterparty = debit.name,
                    isHidden = !preferences.billReminders,
                )
            }
        (standingOrders as? Result.Success)?.data.orEmpty().forEach { order ->
            val next = order.nextPaymentDate ?: return@forEach
            if (getNextPaymentDate.forStandingOrder(next, order.frequency, today) != tomorrow) return@forEach
            due += AppNotification(
                id = "so:${order.standingOrderId}:$tomorrow",
                type = NotificationType.STANDING_ORDER_DUE,
                occurredAt = clock.instant(),
                amount = order.nextPaymentAmount.abs(),
                counterparty = order.payee,
                isHidden = !preferences.billReminders,
            )
        }
        if (due.isNotEmpty()) (notificationRepository.record(due) as? Result.Success)?.let { created += it.data }
        return null
    }

    private suspend fun syncPayments(preferences: NotificationPreferences, created: MutableList<AppNotification>) {
        for (payment in trackedPaymentRepository.getTracked()) {
            val expired = Duration.between(payment.createdAt, clock.instant()) > TRACKING_LIMIT
            val type = when (val result = paymentStatusLookup.getOutcome(payment.paymentId)) {
                is Result.Success -> when (result.data) {
                    PaymentOutcome.SENT -> NotificationType.PAYMENT_SENT
                    PaymentOutcome.FAILED -> NotificationType.PAYMENT_FAILED
                    PaymentOutcome.IN_PROGRESS -> null
                }
                is Result.Error -> {
                    if (result.error == DataError.NetworkError.NOT_FOUND) trackedPaymentRepository.stopTracking(payment.paymentId)
                    null
                }
            }
            if (type == null) {
                if (expired) trackedPaymentRepository.stopTracking(payment.paymentId)
                continue
            }
            val recorded = notificationRepository.record(
                listOf(
                    AppNotification(
                        id = "payment:${payment.paymentId}",
                        type = type,
                        occurredAt = clock.instant(),
                        amount = payment.amount,
                        counterparty = payment.payeeName,
                        isHidden = !preferences.transactionAlerts,
                    ),
                ),
            )
            if (recorded is Result.Success) {
                created += recorded.data
                trackedPaymentRepository.stopTracking(payment.paymentId)
            }
        }
    }

    /**
     * Every settled transaction is recorded once, shown or not, so that turning
     * a toggle on or lowering the threshold never replays old ones.
     */
    private fun Transaction.toNotification(preferences: NotificationPreferences, silent: Boolean): AppNotification {
        val isCredit = transactionType == TransactionType.CREDIT
        val isLarge = !isCredit && amount.abs() > preferences.largeThreshold
        val wanted = if (isCredit) preferences.transactionAlerts else isLarge && preferences.largeTransactionAlerts
        return AppNotification(
            id = "txn:$transactionId",
            type = when {
                isCredit -> NotificationType.CREDIT_RECEIVED
                isLarge -> NotificationType.LARGE_DEBIT
                else -> NotificationType.DEBIT
            },
            occurredAt = minOf(timestamp, clock.instant()),
            amount = amount.abs(),
            counterparty = merchantName?.takeIf { it.isNotBlank() } ?: description,
            isHidden = silent || !wanted,
        )
    }

    private fun Result<*, DataError>.isUnauthorized(): Boolean =
        this is Result.Error && error == DataError.NetworkError.UNAUTHORIZED

    companion object {
        const val LOOKBACK_DAYS = 7L
        val TRACKING_LIMIT: Duration = Duration.ofDays(3)
    }
}
