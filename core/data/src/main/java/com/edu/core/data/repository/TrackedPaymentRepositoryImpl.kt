package com.edu.core.data.repository

import com.edu.core.database.dao.TrackedPaymentDao
import com.edu.core.database.entity.TrackedPaymentEntity
import com.edu.core.domain.model.TrackedPayment
import com.edu.core.domain.repository.TrackedPaymentRepository
import kotlinx.coroutines.CancellationException
import java.math.BigDecimal
import java.time.Instant

class TrackedPaymentRepositoryImpl(
    private val dao: TrackedPaymentDao,
) : TrackedPaymentRepository {

    override suspend fun track(payment: TrackedPayment) {
        guarded {
            dao.upsert(
                TrackedPaymentEntity(
                    paymentId = payment.paymentId,
                    amount = payment.amount.toPlainString(),
                    payeeName = payment.payeeName,
                    createdAtEpochMillis = payment.createdAt.toEpochMilli(),
                ),
            )
        }
    }

    override suspend fun getTracked(): List<TrackedPayment> = guarded {
        dao.getAll().map {
            TrackedPayment(it.paymentId, BigDecimal(it.amount), it.payeeName, Instant.ofEpochMilli(it.createdAtEpochMillis))
        }
    }.orEmpty()

    override suspend fun stopTracking(paymentId: String) {
        guarded { dao.delete(paymentId) }
    }

    private suspend fun <T> guarded(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
