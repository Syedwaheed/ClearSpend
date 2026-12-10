package com.edu.core.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.storage.NotificationPreferencesStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

private val TRANSACTION_ALERTS = booleanPreferencesKey("notifications_enabled")
private val BILL_REMINDERS = booleanPreferencesKey("bill_reminders_enabled")
private val LARGE_ALERTS = booleanPreferencesKey("large_transaction_alerts_enabled")
private val LARGE_THRESHOLD = stringPreferencesKey("large_transaction_threshold")

class DataStoreNotificationPreferencesStorage(
    private val dataStore: DataStore<Preferences>,
) : NotificationPreferencesStorage {

    override fun observe(): Flow<NotificationPreferences> = dataStore.data
        .map { prefs ->
            val defaults = NotificationPreferences()
            NotificationPreferences(
                transactionAlerts = prefs[TRANSACTION_ALERTS] ?: defaults.transactionAlerts,
                billReminders = prefs[BILL_REMINDERS] ?: defaults.billReminders,
                largeTransactionAlerts = prefs[LARGE_ALERTS] ?: defaults.largeTransactionAlerts,
                largeThreshold = prefs[LARGE_THRESHOLD]?.toBigDecimalOrNull() ?: defaults.largeThreshold,
            )
        }
        .distinctUntilChanged()

    override suspend fun setTransactionAlerts(enabled: Boolean) {
        dataStore.edit { it[TRANSACTION_ALERTS] = enabled }
    }

    override suspend fun setBillReminders(enabled: Boolean) {
        dataStore.edit { it[BILL_REMINDERS] = enabled }
    }

    override suspend fun setLargeTransactionAlerts(enabled: Boolean) {
        dataStore.edit { it[LARGE_ALERTS] = enabled }
    }

    override suspend fun setLargeThreshold(amount: BigDecimal) {
        dataStore.edit { it[LARGE_THRESHOLD] = amount.toPlainString() }
    }
}
