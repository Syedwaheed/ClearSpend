package com.edu.core.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.edu.core.domain.cache.CacheUsage
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.storage.UserDataCache
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

private val LAST_SYNC_EPOCH_MILLIS = longPreferencesKey("last_sync_epoch_millis")

/**
 * The last-sync time is persisted (so a cold start offline can still say
 * "Showing data from 14:32"); whether the current data is from the cache is
 * per-process state and starts as "fresh".
 */
class DataStoreSyncStatusStorage(
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) : SyncStatusStorage, UserDataCache {

    @Volatile
    private var servingCache: Boolean = false

    override suspend fun recordSuccessfulSync() {
        servingCache = false
        dataStore.edit { it[LAST_SYNC_EPOCH_MILLIS] = clock.millis() }
    }

    override suspend fun recordServedFromCache() {
        servingCache = true
    }

    override suspend fun getLastSyncedAt(): Instant? =
        dataStore.data.first()[LAST_SYNC_EPOCH_MILLIS]?.let(Instant::ofEpochMilli)

    /**
     * Inside [com.edu.core.domain.cache.trackingCacheUse] this is about that
     * load's own reads; outside it, about the most recent read.
     */
    override suspend fun getOfflineSince(): Instant? {
        val fromCache = currentCoroutineContext()[CacheUsage]?.servedFromCache ?: servingCache
        return if (fromCache) getLastSyncedAt() else null
    }

    override suspend fun markSynced(key: String, from: LocalDate?) {
        val preference = syncedKey(key)
        val day = from?.toEpochDay() ?: Long.MIN_VALUE
        dataStore.edit { it[preference] = minOf(it[preference] ?: day, day) }
    }

    override suspend fun hasSynced(key: String, from: LocalDate?): Boolean {
        val coveredFrom = dataStore.data.first()[syncedKey(key)] ?: return false
        return from == null || coveredFrom <= from.toEpochDay()
    }

    /** The persisted markers go with [DataStoreUserDataCache]; this drops the per-process flag. */
    override suspend fun clear() {
        servingCache = false
    }

    private fun syncedKey(key: String) = longPreferencesKey("synced:$key")
}
