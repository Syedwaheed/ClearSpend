package com.edu.feature.analytics.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.edu.core.data.cache.networkFirstList
import com.edu.core.data.storage.DataStoreSyncStatusStorage
import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.Provider
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.DirectDebitRepository
import com.edu.core.domain.repository.StandingOrderRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.model.RecurringPayments
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock

/** Parallel reads: one served from the cache must show the banner, whichever finishes last. */
class AnalyticsOfflineFlagTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `Should flag offline When a cached read is followed by a fresh one`() = runTest {
        val syncStatus = DataStoreSyncStatusStorage(
            PreferenceDataStoreFactory.create { File(folder.root, "sync.preferences_pb") },
            Clock.systemUTC(),
        )
        syncStatus.recordSuccessfulSync()
        val account = Account("a", AccountType.TRANSACTION, "a", provider = Provider("p", "Bank"), accountNumber = AccountNumber())
        val debit = DirectDebit("dd", "a", "EDF", DirectDebitStatus.ACTIVE, null, null)
        val accounts: AccountRepository = mockk()
        val directDebits: DirectDebitRepository = mockk()
        val standingOrders: StandingOrderRepository = mockk()
        coEvery { accounts.getAccounts() } returns Result.Success(listOf(account))
        // Served from the cache first...
        coEvery { directDebits.getDirectDebits("a") } coAnswers {
            networkFirstList(
                syncStatus = syncStatus,
                fetch = { Result.Error(DataError.NetworkError.NO_INTERNET) },
                saveToCache = {},
                readCache = { listOf(debit) },
            )
        }
        // ...then a read that succeeds finishes last.
        coEvery { standingOrders.getStandingOrders("a") } coAnswers {
            delay(100)
            syncStatus.recordSuccessfulSync()
            Result.Success(emptyList())
        }
        val repository = AnalyticsRepositoryImpl(
            accounts, mockk<TransactionRepository>(), directDebits, standingOrders, syncStatus, Clock.systemUTC(),
        )

        val result = repository.getRecurringPayments() as Result.Success<RecurringPayments>

        assertNotNull(result.data.offlineSince)
    }
}
