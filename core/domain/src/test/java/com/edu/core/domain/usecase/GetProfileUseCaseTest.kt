package com.edu.core.domain.usecase

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.UserInfo
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.UserInfoRepository
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class GetProfileUseCaseTest {

    private val userInfo: UserInfoRepository = mockk {
        coEvery { getUserInfo() } returns Result.Success(UserInfo(fullName = "Jane Doe", emails = listOf("j@x.test")))
    }
    private val accounts: AccountRepository = mockk {
        coEvery { getAccounts() } returns Result.Success(listOf(account("Mock"), account("Mock"), account("Other")))
    }
    private val preferences: UserPreferencesStorage = mockk {
        every { observeMemberSinceEpochDay() } returns flowOf(LocalDate.of(2025, 1, 5).toEpochDay())
    }
    private val syncStatus: SyncStatusStorage = mockk { coEvery { getOfflineSince() } returns null }
    private val getProfile = GetProfileUseCase(userInfo, accounts, preferences, syncStatus)

    private fun account(bank: String): Account = mockk { every { provider.displayName } returns bank }

    private suspend fun profile() = (getProfile() as Result.Success).data

    @Test
    fun `Should list each connected bank once`() = runTest {
        assertEquals(listOf("Mock", "Other"), profile().connectedBanks)
    }

    @Test
    fun `Should take the first email`() = runTest {
        assertEquals("j@x.test", profile().email)
    }

    @Test
    fun `Should read the member since date`() = runTest {
        assertEquals(LocalDate.of(2025, 1, 5), profile().memberSince)
    }

    @Test
    fun `Should still show the banks When info fails`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)

        assertEquals(2, profile().connectedBanks?.size)
    }

    @Test
    fun `Should fail When both calls fail`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        coEvery { accounts.getAccounts() } returns Result.Error(DataError.NetworkError.NO_INTERNET)

        assertEquals(Result.Error(DataError.NetworkError.NO_INTERNET), getProfile())
    }

    @Test
    fun `Should fail with UNAUTHORIZED When either call is rejected`() = runTest {
        coEvery { userInfo.getUserInfo() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), getProfile())
    }
}
