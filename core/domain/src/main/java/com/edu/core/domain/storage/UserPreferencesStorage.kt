package com.edu.core.domain.storage

import kotlinx.coroutines.flow.Flow

interface UserPreferencesStorage {
    suspend fun setConsentDateEpochDay(epochDay: Long)
    fun observeConsentDateEpochDay(): Flow<Long?>

    suspend fun setLastLoginEpochMillis(epochMillis: Long)
    fun observeLastLoginEpochMillis(): Flow<Long?>

    suspend fun setBiometricEnabled(enabled: Boolean)
    fun observeBiometricEnabled(): Flow<Boolean>

    suspend fun setNotificationsEnabled(enabled: Boolean)
    fun observeNotificationsEnabled(): Flow<Boolean>

    /** Set once the user finishes (or skips) onboarding screens 02-04. */
    suspend fun setOnboardingCompleted(completed: Boolean)
    fun observeOnboardingCompleted(): Flow<Boolean>

    /** The day a bank was first connected on this device ("Member since" on Profile). */
    fun observeMemberSinceEpochDay(): Flow<Long?> = observeConsentDateEpochDay()
}
