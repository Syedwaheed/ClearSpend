package com.edu.core.domain.model

import java.math.BigDecimal
import java.time.Instant

/** The ClearSpend wallet: the backend's TrueLayer merchant account. Amounts are in pounds (major units). */
data class Wallet(
    val walletId: String,
    val available: BigDecimal,
    val current: BigDecimal,
    val currency: String = "GBP",
)

enum class WalletTransactionDirection { CREDIT, DEBIT }

/**
 * One entry of the wallet ledger. [amount] is always positive; [direction] says which way it moved.
 * [occurredAt] is null when the backend sent no usable date.
 */
data class WalletTransaction(
    val transactionId: String,
    val direction: WalletTransactionDirection,
    val amount: BigDecimal,
    val currency: String,
    val kind: String,
    val status: String?,
    val occurredAt: Instant?,
)
