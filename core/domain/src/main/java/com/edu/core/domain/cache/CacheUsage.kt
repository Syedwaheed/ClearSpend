package com.edu.core.domain.cache

import kotlinx.coroutines.withContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Remembers whether ANY read of one load was served from the cache. Parallel
 * children share the element, so the order they finish in does not matter.
 */
class CacheUsage : AbstractCoroutineContextElement(Key) {
    @Volatile
    var servedFromCache: Boolean = false

    companion object Key : CoroutineContext.Key<CacheUsage>
}

/** Wrap one screen load whose offline banner depends on several reads. */
suspend fun <T> trackingCacheUse(block: suspend () -> T): T = withContext(CacheUsage()) { block() }
