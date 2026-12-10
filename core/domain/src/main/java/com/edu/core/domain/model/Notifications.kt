package com.edu.core.domain.model

import java.math.BigDecimal
import java.time.Instant

enum class NotificationType {
    LARGE_DEBIT,
    DEBIT,
    CREDIT_RECEIVED,
    DIRECT_DEBIT_DUE,
    STANDING_ORDER_DUE,
    PAYMENT_SENT,
    PAYMENT_FAILED,
}

/**
 * One local notification. [id] is derived from what it is about, so the same
 * event is only ever recorded once. A hidden one is remembered for that
 * de-duplication but never shown (its toggle was off, or it predates the
 * first sync).
 */
data class AppNotification(
    val id: String,
    val type: NotificationType,
    val occurredAt: Instant,
    /** Always positive. */
    val amount: BigDecimal,
    /** Merchant, payer or payee. */
    val counterparty: String,
    val isRead: Boolean = false,
    val isHidden: Boolean = false,
)

data class NotificationPreferences(
    val transactionAlerts: Boolean = true,
    val billReminders: Boolean = true,
    val largeTransactionAlerts: Boolean = false,
    /** A debit strictly above this is "large". */
    val largeThreshold: BigDecimal = DEFAULT_THRESHOLD,
) {
    companion object {
        val DEFAULT_THRESHOLD: BigDecimal = BigDecimal("500")
        val THRESHOLD_OPTIONS: List<BigDecimal> = listOf("100", "250", "500", "1000").map(::BigDecimal)
    }
}

enum class NotificationPeriod { TODAY, YESTERDAY, THIS_WEEK }

data class NotificationGroup(
    val period: NotificationPeriod,
    val notifications: List<AppNotification>,
)

/** A payment this app created, watched until the backend gives it a final status. */
data class TrackedPayment(
    val paymentId: String,
    val amount: BigDecimal,
    val payeeName: String,
    val createdAt: Instant,
)

enum class PaymentOutcome { IN_PROGRESS, SENT, FAILED }
