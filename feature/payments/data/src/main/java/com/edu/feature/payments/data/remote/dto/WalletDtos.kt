package com.edu.feature.payments.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /wallet` on the ClearSpend backend. */
@Serializable
data class WalletDto(
    @SerialName("id") val id: String,
    @SerialName("currency") val currency: String,
    @SerialName("available_balance_in_minor") val availableBalanceInMinor: Long,
    @SerialName("current_balance_in_minor") val currentBalanceInMinor: Long,
)

/** One entry of `GET /wallet/transactions`; `direction` is "credit" or "debit". */
@Serializable
data class WalletTransactionDto(
    @SerialName("id") val id: String,
    @SerialName("type") val type: String,
    @SerialName("direction") val direction: String,
    @SerialName("currency") val currency: String,
    @SerialName("amount_in_minor") val amountInMinor: Long,
    @SerialName("status") val status: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("settled_at") val settledAt: String? = null,
)

@Serializable
data class WalletTransactionsDto(
    @SerialName("items") val items: List<WalletTransactionDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
)
