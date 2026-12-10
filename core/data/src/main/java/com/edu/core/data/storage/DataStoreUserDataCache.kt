package com.edu.core.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.edu.core.domain.storage.UserDataCache

private val ONBOARDING = booleanPreferencesKey("onboarding_completed")

/**
 * Sign-out: resets consent date, last login, toggles and sync markers. Only
 * "onboarding seen" stays, so the next start goes to Connect Bank.
 */
class DataStoreUserDataCache(
    private val dataStore: DataStore<Preferences>,
) : UserDataCache {
    override suspend fun clear() {
        dataStore.edit { prefs ->
            val onboarding = prefs[ONBOARDING]
            prefs.clear()
            if (onboarding != null) prefs[ONBOARDING] = onboarding
        }
    }
}
