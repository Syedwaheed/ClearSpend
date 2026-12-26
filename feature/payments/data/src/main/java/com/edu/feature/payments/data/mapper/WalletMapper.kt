package com.edu.feature.payments.data.mapper

import com.edu.core.domain.model.Wallet
import com.edu.core.domain.model.WalletTransaction
import com.edu.core.domain.model.WalletTransactionDirection
import com.edu.feature.payments.data.remote.dto.WalletDto
import com.edu.feature.payments.data.remote.dto.WalletTransactionDto
import java.math.BigDecimal
import java.time.Instant
import java.time.format.DateTimeParseException

/** DTO → domain for the wallet. Minor units become pounds here. */
class WalletMapper {

    fun toDomain(dto: WalletDto): Wallet = Wallet(
        walletId = dto.id,
        available = fromMinor(dto.availableBalanceInMinor),
        current = fromMinor(dto.currentBalanceInMinor),
        currency = dto.currency,
    )

    fun toDomain(dto: WalletTransactionDto): WalletTransaction = WalletTransaction(
        transactionId = dto.id,
        direction = if (dto.direction.equals("debit", ignoreCase = true)) {
            WalletTransactionDirection.DEBIT
        } else {
            WalletTransactionDirection.CREDIT
        },
        amount = fromMinor(dto.amountInMinor),
        currency = dto.currency,
        kind = dto.type,
        status = dto.status,
        // Payouts carry created_at; external payments only settled_at.
        occurredAt = parse(dto.createdAt) ?: parse(dto.settledAt),
    )

    private fun fromMinor(minor: Long): BigDecimal = BigDecimal.valueOf(minor, 2)

    private fun parse(value: String?): Instant? = try {
        value?.let(Instant::parse)
    } catch (e: DateTimeParseException) {
        null
    }
}
