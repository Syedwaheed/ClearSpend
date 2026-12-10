package com.edu.core.domain.storage

import com.edu.core.domain.model.NotificationPreferences
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

/** The notification toggles and threshold of Profile & Settings (23), kept on the device. */
interface NotificationPreferencesStorage {
    fun observe(): Flow<NotificationPreferences>
    suspend fun setTransactionAlerts(enabled: Boolean)
    suspend fun setBillReminders(enabled: Boolean)
    suspend fun setLargeTransactionAlerts(enabled: Boolean)
    suspend fun setLargeThreshold(amount: BigDecimal)
}
