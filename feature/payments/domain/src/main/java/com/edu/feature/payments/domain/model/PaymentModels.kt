package com.edu.feature.payments.domain.model

import java.math.BigDecimal

/** Payment status from the backend (TrueLayer v3). EXECUTED is the final success for payee payments; SETTLED never arrives for them. */
enum class PaymentStatus {
    AUTHORIZATION_REQUIRED,
    AUTHORIZING,
    AUTHORIZED,
    EXECUTED,
    SETTLED,
    FAILED,
    ;

    /** Polling stops here: the money has been sent (EXECUTED/SETTLED) or the payment failed. */
    val isTerminal: Boolean get() = this == EXECUTED || this == SETTLED || this == FAILED

    val isSuccess: Boolean get() = this == EXECUTED || this == SETTLED
}

/** The four failure screens (35-38); see DESIGN_SPEC §5 "Failure reason → UI". */
enum class PaymentFailureKind {
    INSUFFICIENT_FUNDS,
    CANCELED,
    INVALID_DETAILS,
    BANK_DECLINED,
}

/** Everything `POST /v3/payments` needs. [sortCode] holds six digits, no dashes. */
data class PaymentRequest(
    val amount: BigDecimal,
    val currency: String = "GBP",
    val beneficiaryName: String,
    val sortCode: String,
    val accountNumber: String,
    val reference: String,
    val userName: String?,
    val userEmail: String?,
)

/**
 * `POST /v3/payments` response. [requiresExternalAuthorisation] is true when
 * the user must approve it in the TrueLayer SDK / their bank app; the debug
 * fake approves on its own.
 */
data class PaymentCreated(
    val paymentId: String,
    val resourceToken: String,
    val status: PaymentStatus,
    val requiresExternalAuthorisation: Boolean,
)

/** `GET /v3/payments/{id}`; [failureStage] / [failureReason] are only set when [status] is FAILED. */
data class PaymentStatusUpdate(
    val paymentId: String,
    val status: PaymentStatus,
    val failureStage: String? = null,
    val failureReason: String? = null,
)

/**
 * A person or business that can be paid. Payees derived from past transfers
 * only carry a [name]; saved payees also carry the bank details.
 */
data class Payee(
    val name: String,
    val sortCode: String? = null,
    val accountNumber: String? = null,
    val isSaved: Boolean = false,
)

/** Confirmation of Payee outcome; UNVERIFIED is the default because the sandbox has no CoP. */
enum class PayeeCheckStatus {
    MATCH,
    CLOSE_MATCH,
    UNVERIFIED,
}

data class PayeeCheck(
    val status: PayeeCheckStatus,
    /** The name the receiving bank holds, when it told us. */
    val registeredName: String? = null,
) {
    companion object {
        val Unverified = PayeeCheck(PayeeCheckStatus.UNVERIFIED)
    }
}

/** How an amount sits against the account (screens 28-30). INVALID means empty or zero. */
enum class AmountStatus {
    OK,
    OVERDRAFT,
    OVER_LIMIT,
    INVALID,
}

data class AmountCheck(
    val status: AmountStatus,
    val amount: BigDecimal? = null,
    /** How far into the arranged overdraft the payment goes (OVERDRAFT only). */
    val overdraftUsed: BigDecimal = BigDecimal.ZERO,
    /** How far above available + overdraft the payment is (OVER_LIMIT only). */
    val overLimitBy: BigDecimal = BigDecimal.ZERO,
) {
    val canContinue: Boolean get() = status == AmountStatus.OK || status == AmountStatus.OVERDRAFT
}

data class PayeeDetailsValidation(
    val nameValid: Boolean,
    val sortCodeValid: Boolean,
    val accountNumberValid: Boolean,
    val referenceValid: Boolean,
) {
    val isValid: Boolean get() = nameValid && sortCodeValid && accountNumberValid && referenceValid

    /** The three fields Confirmation of Payee needs. */
    val canCheckPayee: Boolean get() = nameValid && sortCodeValid && accountNumberValid
}

/** Debug-only outcomes the fake can be forced into (chips on screen 31). */
enum class SimulatedOutcome {
    INSUFFICIENT_FUNDS,
    CANCELED,
    INVALID_ACCOUNT_DETAILS,
    PROVIDER_REJECTED,
}
