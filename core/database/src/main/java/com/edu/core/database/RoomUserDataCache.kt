package com.edu.core.database

import com.edu.core.domain.storage.UserDataCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Sign-out: every Room table, saved payees included. */
class RoomUserDataCache(
    private val database: ClearSpendDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : UserDataCache {
    override suspend fun clear() = withContext(dispatcher) { database.clearAllTables() }
}
