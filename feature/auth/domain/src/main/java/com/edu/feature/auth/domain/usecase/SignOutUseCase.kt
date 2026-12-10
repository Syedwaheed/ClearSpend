package com.edu.feature.auth.domain.usecase

import com.edu.core.domain.storage.UserDataCache
import com.edu.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Deletes the tokens and then everything held about the user: Room, preferences
 * and in-memory snapshots. It finishes even if the screen that asked goes away,
 * and one cache failing does not stop the others.
 */
class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val caches: List<UserDataCache>,
) {
    suspend operator fun invoke() = withContext(NonCancellable) {
        // Tokens first, so nothing can fetch again while the rest is being cleared.
        authRepository.signOut()
        caches.forEach { cache ->
            try {
                cache.clear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep going: a partial sign-out is worse than one failed cache.
            }
        }
    }
}
