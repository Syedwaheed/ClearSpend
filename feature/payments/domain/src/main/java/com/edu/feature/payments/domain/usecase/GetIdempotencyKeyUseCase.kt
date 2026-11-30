package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider

/**
 * One `Idempotency-Key` per payment attempt: a new key the first time, the
 * same key on "Try again" after a network failure so the payment can never be
 * sent twice (DESIGN_SPEC §5).
 */
class GetIdempotencyKeyUseCase(
    private val keyProvider: IdempotencyKeyProvider,
) {
    operator fun invoke(existingKey: String?): String =
        existingKey?.takeIf { it.isNotBlank() } ?: keyProvider.generate()
}
