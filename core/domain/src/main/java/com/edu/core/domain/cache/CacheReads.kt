package com.edu.core.domain.cache

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** While this is in the coroutine context, repositories answer from Room only (no network call). */
class CacheOnly : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<CacheOnly>
}

suspend fun isCacheOnlyRead(): Boolean = currentCoroutineContext()[CacheOnly] != null

/**
 * Offline-first first paint: a ViewModel shows what Room already holds, then
 * runs the same load again against the network (which falls back to Room).
 */
interface CacheReads {
    /** [load]'s data using only the cache, or null when the cache cannot answer. */
    suspend fun <T> read(load: suspend () -> Result<T, DataError>): T?
}

/** Network pass only. The default for ViewModels built without a cache. */
object NoCacheReads : CacheReads {
    override suspend fun <T> read(load: suspend () -> Result<T, DataError>): T? = null
}

object RoomCacheReads : CacheReads {
    override suspend fun <T> read(load: suspend () -> Result<T, DataError>): T? =
        withContext(CacheOnly()) { (load() as? Result.Success)?.data }
}
