package com.edu.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.edu.core.database.entity.TrackedPaymentEntity

@Dao
interface TrackedPaymentDao {

    @Upsert
    suspend fun upsert(payment: TrackedPaymentEntity)

    @Query("SELECT * FROM tracked_payments ORDER BY createdAtEpochMillis")
    suspend fun getAll(): List<TrackedPaymentEntity>

    @Query("DELETE FROM tracked_payments WHERE paymentId = :paymentId")
    suspend fun delete(paymentId: String)
}
