package com.edu.core.domain.storage

/** Anything holding the user's data (on disk or in memory). Sign-out clears every one. */
fun interface UserDataCache {
    suspend fun clear()
}
