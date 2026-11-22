package com.edu.feature.payments.data.repository

import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider
import java.util.UUID

class UuidIdempotencyKeyProvider : IdempotencyKeyProvider {
    override fun generate(): String = UUID.randomUUID().toString()
}
