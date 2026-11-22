package com.edu.feature.payments.data.mapper

import com.edu.feature.payments.data.remote.dto.BeneficiaryDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import com.edu.feature.payments.data.remote.dto.PaymentUserDto
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import java.math.RoundingMode

/** DTO ↔ domain for the ClearSpend payments backend. */
class PaymentMapper {

    fun toDto(request: PaymentRequest): CreatePaymentRequestDto = CreatePaymentRequestDto(
        amountInMinor = request.amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact(),
        currency = request.currency,
        reference = request.reference,
        user = PaymentUserDto(name = request.userName, email = request.userEmail),
        beneficiary = BeneficiaryDto(
            accountHolderName = request.beneficiaryName,
            sortCode = request.sortCode,
            accountNumber = request.accountNumber,
        ),
    )

    fun toDomain(dto: CreatePaymentResponseDto, requiresExternalAuthorisation: Boolean): PaymentCreated = PaymentCreated(
        paymentId = dto.id,
        resourceToken = dto.resourceToken,
        status = toStatus(dto.status),
        requiresExternalAuthorisation = requiresExternalAuthorisation,
    )

    fun toDomain(dto: PaymentDto): PaymentStatusUpdate = PaymentStatusUpdate(
        paymentId = dto.id,
        status = toStatus(dto.status),
        failureStage = dto.failureStage,
        failureReason = dto.failureReason,
    )

    /** An unrecognised status is treated as "still in progress" so polling carries on. */
    fun toStatus(status: String): PaymentStatus = when (status.lowercase()) {
        "authorization_required" -> PaymentStatus.AUTHORIZATION_REQUIRED
        "authorizing" -> PaymentStatus.AUTHORIZING
        "authorized" -> PaymentStatus.AUTHORIZED
        "executed" -> PaymentStatus.EXECUTED
        "settled" -> PaymentStatus.SETTLED
        "failed" -> PaymentStatus.FAILED
        else -> PaymentStatus.AUTHORIZING
    }
}
