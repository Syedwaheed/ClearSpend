package com.edu.core.data.storage

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.edu.core.domain.model.NotificationPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate

class Phase7StorageTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create { File(folder.root, "prefs.preferences_pb") }
    }
    private val userPreferences by lazy { DataStoreUserPreferencesStorage(dataStore) }
    private val notificationPreferences by lazy { DataStoreNotificationPreferencesStorage(dataStore) }
    private val syncStatus by lazy { DataStoreSyncStatusStorage(dataStore, Clock.systemUTC()) }

    @Test
    fun `Should start with the default notification preferences`() = runTest {
        assertEquals(NotificationPreferences(), notificationPreferences.observe().first())
    }

    @Test
    fun `Should store the large transaction threshold`() = runTest {
        notificationPreferences.setLargeThreshold(BigDecimal("250"))

        assertEquals(BigDecimal("250"), notificationPreferences.observe().first().largeThreshold)
    }

    @Test
    fun `Should keep member since When consent is renewed`() = runTest {
        userPreferences.setConsentDateEpochDay(100L)
        userPreferences.setConsentDateEpochDay(190L)

        assertEquals(100L, userPreferences.observeMemberSinceEpochDay().first())
    }

    @Test
    fun `Should reset consent On sign out`() = runTest {
        userPreferences.setConsentDateEpochDay(100L)

        DataStoreUserDataCache(dataStore).clear()

        assertEquals(null, userPreferences.observeConsentDateEpochDay().first())
    }

    @Test
    fun `Should keep onboarding completed On sign out`() = runTest {
        userPreferences.setOnboardingCompleted(true)

        DataStoreUserDataCache(dataStore).clear()

        assertEquals(true, userPreferences.observeOnboardingCompleted().first())
    }

    @Test
    fun `Should forget what was synced On sign out`() = runTest {
        syncStatus.markSynced("accounts")

        DataStoreUserDataCache(dataStore).clear()

        assertEquals(false, syncStatus.hasSynced("accounts"))
    }

    @Test
    fun `Should not claim coverage of days older than any sync`() = runTest {
        syncStatus.markSynced("transactions/a", LocalDate.of(2026, 9, 1))

        assertEquals(false, syncStatus.hasSynced("transactions/a", LocalDate.of(2026, 6, 1)))
    }

    @Test
    fun `Should cover a later window than the one synced`() = runTest {
        syncStatus.markSynced("transactions/a", LocalDate.of(2026, 9, 1))

        assertEquals(true, syncStatus.hasSynced("transactions/a", LocalDate.of(2026, 9, 10)))
    }
}
