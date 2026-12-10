package com.edu.feature.dashboard.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.edu.core.data.storage.DataStoreSyncStatusStorage
import com.edu.core.database.dao.DirectDebitDao
import com.edu.core.domain.util.Result
import com.edu.feature.dashboard.data.fake.json
import com.edu.feature.dashboard.data.fake.mockDataClient
import com.edu.feature.dashboard.data.remote.TrueLayerRecurringPaymentsApi
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock

class OfflineEmptyListTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dao: DirectDebitDao = mockk(relaxed = true)

    @Test
    fun `Should return an empty list When offline after the bank returned none`() = runTest {
        coEvery { dao.getDirectDebits(any()) } returns emptyList()
        var online = true
        val repository = DirectDebitRepositoryImpl(
            api = TrueLayerRecurringPaymentsApi(
                mockDataClient { if (online) json("""{"results":[]}""") else throw IOException("offline") },
            ),
            directDebitDao = dao,
            syncStatus = DataStoreSyncStatusStorage(
                PreferenceDataStoreFactory.create { File(folder.root, "sync.preferences_pb") },
                Clock.systemUTC(),
            ),
        )
        repository.getDirectDebits("acc-1")
        online = false

        assertEquals(Result.Success(emptyList<Any>()), repository.getDirectDebits("acc-1"))
    }
}
