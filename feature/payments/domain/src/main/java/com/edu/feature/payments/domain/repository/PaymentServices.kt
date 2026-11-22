package com.edu.feature.payments.domain.repository

import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.SimulatedOutcome

/**
 * Confirmation of Payee. TrueLayer's sandbox does not support it, so the real
 * implementation answers UNVERIFIED; the debug fake can answer MATCH / CLOSE_MATCH.
 */
interface ConfirmationOfPayee {
    suspend fun check(name: String, sortCode: String, accountNumber: String): PayeeCheck
}

/** Source of a fresh `Idempotency-Key` (a UUID in production, fixed in tests). */
interface IdempotencyKeyProvider {
    fun generate(): String
}

/**
 * Lets debug builds force the fake payments API into a failure. [isAvailable]
 * is false in every build that talks to the real API, which hides the chips.
 */
interface PaymentSimulator {
    val isAvailable: Boolean

    /** Applies to payments created after this call; null means "succeed". */
    fun simulate(outcome: SimulatedOutcome?)
}
