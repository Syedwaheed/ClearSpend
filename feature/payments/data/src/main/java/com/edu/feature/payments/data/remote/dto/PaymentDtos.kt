package com.edu.feature.payments.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body of `POST /payments` on the ClearSpend backend (android-integration.md). Null fields are omitted. */
@Serializable
data class CreatePaymentRequestDto(
    @SerialName("amount_in_minor") val amountInMinor: Long,
    @SerialName("currency") val currency: String,
    @SerialName("reference") val reference: String,
    @SerialName("user") val user: PaymentUserDto,
    /** Optional payee; when omitted the backend pays its own merchant account. */
    @SerialName("beneficiary") val beneficiary: BeneficiaryDto? = null,
)

/** UK sort code + account number payee. [sortCode] may carry dashes; the backend cleans it to 6 digits. */
@Serializable
data class BeneficiaryDto(
    @SerialName("account_holder_name") val accountHolderName: String,
    @SerialName("sort_code") val sortCode: String,
    @SerialName("account_number") val accountNumber: String,
)

/** The paying user. TrueLayer needs `name` plus `email` or `phone`; `id` reuses an existing user. */
@Serializable
data class PaymentUserDto(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("phone") val phone: String? = null,
)

/** `POST /payments` → 201. `hosted_page_url` is always null: the app builds the page link itself. */
@Serializable
data class CreatePaymentResponseDto(
    @SerialName("id") val id: String,
    @SerialName("resource_token") val resourceToken: String,
    @SerialName("status") val status: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("hosted_page_url") val hostedPageUrl: String? = null,
)

/** `GET /payments/{id}`; the failure fields exist only when `status == "failed"`. */
@Serializable
data class PaymentDto(
    @SerialName("id") val id: String,
    @SerialName("status") val status: String,
    @SerialName("failure_stage") val failureStage: String? = null,
    @SerialName("failure_reason") val failureReason: String? = null,
)
