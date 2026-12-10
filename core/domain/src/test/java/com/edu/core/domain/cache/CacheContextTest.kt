package com.edu.core.domain.cache

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CacheContextTest {

    @Test
    fun `Should mark the load as cache only`() = runTest {
        assertEquals(true, RoomCacheReads.read { Result.Success(isCacheOnlyRead()) })
    }

    @Test
    fun `Should answer null When the cache cannot`() = runTest {
        assertNull(RoomCacheReads.read<Int> { Result.Error(DataError.NetworkError.NOT_FOUND) })
    }

    @Test
    fun `Should see a cache read made by a child coroutine`() = runTest {
        val served = trackingCacheUse {
            coroutineScope { async { currentCoroutineContext()[CacheUsage]!!.servedFromCache = true }.await() }
            currentCoroutineContext()[CacheUsage]!!.servedFromCache
        }

        assertEquals(true, served)
    }
}
