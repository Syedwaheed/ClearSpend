package com.edu.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.edu.core.database.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications WHERE isHidden = 0 ORDER BY occurredAtEpochMillis DESC")
    fun observeVisible(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isHidden = 0 AND isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    /** -1 for each row whose id was already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(notifications: List<NotificationEntity>): List<Long>

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("SELECT EXISTS(SELECT 1 FROM notifications WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    /** [keepType] rows are bookkeeping and never expire. */
    @Query("DELETE FROM notifications WHERE occurredAtEpochMillis < :beforeEpochMillis AND type != :keepType")
    suspend fun deleteOlderThan(beforeEpochMillis: Long, keepType: String)
}
