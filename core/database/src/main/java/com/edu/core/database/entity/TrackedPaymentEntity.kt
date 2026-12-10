package com.edu.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracked_payments")
data class TrackedPaymentEntity(
    @PrimaryKey val paymentId: String,
    val amount: String,
    val payeeName: String,
    val createdAtEpochMillis: Long,
)
