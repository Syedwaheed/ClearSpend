package com.edu.feature.payments.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body of `POST /payouts` on the ClearSpend backend: pays out of the wallet to a UK bank account. */
@Serializable
data class CreatePayoutRequestDto(
    @SerialName("amount_in_minor") val amountInMinor: Long,
    @SerialName("currency") val currency: String,
    @SerialName("reference") val reference: String,
    @SerialName("beneficiary") val beneficiary: BeneficiaryDto,
)

/** `POST /payouts` → 201. */
@Serializable
data class CreatePayoutResponseDto(
    @SerialName("id") val id: String,
    @SerialName("status") val status: String,
)

/** `GET /payouts/{id}`: status is pending, authorized, executed or failed; the reason only when failed. */
@Serializable
data class PayoutDto(
    @SerialName("id") val id: String,
    @SerialName("status") val status: String,
    @SerialName("failure_reason") val failureReason: String? = null,
)
