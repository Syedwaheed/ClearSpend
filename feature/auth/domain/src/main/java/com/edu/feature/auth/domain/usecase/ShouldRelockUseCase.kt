package com.edu.feature.auth.domain.usecase

import com.edu.core.domain.storage.UserPreferencesStorage
import kotlinx.coroutines.flow.first
import java.time.Duration

/**
 * Whether the app must ask for biometrics again after being in the background.
 * Times are monotonic (`elapsedRealtime`), so changing the clock cannot skip it.
 */
class ShouldRelockUseCase(
    private val userPreferencesStorage: UserPreferencesStorage,
    private val timeout: Duration = DEFAULT_TIMEOUT,
) {
    /** The time part alone, answerable before any storage read. */
    fun isTimedOut(backgroundedAtMillis: Long, nowMillis: Long): Boolean =
        nowMillis - backgroundedAtMillis >= timeout.toMillis()

    suspend operator fun invoke(backgroundedAtMillis: Long, nowMillis: Long): Boolean =
        isTimedOut(backgroundedAtMillis, nowMillis) && userPreferencesStorage.observeBiometricEnabled().first()

    companion object {
        val DEFAULT_TIMEOUT: Duration = Duration.ofMinutes(5)
    }
}
