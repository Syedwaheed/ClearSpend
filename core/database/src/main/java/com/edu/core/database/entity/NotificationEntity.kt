package com.edu.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val occurredAtEpochMillis: Long,
    val amount: String,
    val counterparty: String,
    val isRead: Boolean,
    val isHidden: Boolean,
)
