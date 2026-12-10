package com.edu.core.domain.usecase

import com.edu.core.domain.cache.trackingCacheUse
import com.edu.core.domain.model.Profile
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.UserInfoRepository
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Profile & Settings (23): `/data/v1/info` plus the distinct providers of the
 * connected accounts. A 401 fails with UNAUTHORIZED; the load only fails
 * otherwise when neither call has anything to show.
 */
class GetProfileUseCase(
    private val userInfoRepository: UserInfoRepository,
    private val accountRepository: AccountRepository,
    private val userPreferencesStorage: UserPreferencesStorage,
    private val syncStatus: SyncStatusStorage,
) {
    suspend operator fun invoke(): Result<Profile, DataError> = trackingCacheUse {
        coroutineScope {
            val infoDeferred = async { userInfoRepository.getUserInfo() }
            val accountsDeferred = async { accountRepository.getAccounts() }
            val info = infoDeferred.await()
            val accounts = accountsDeferred.await()

            val errors = listOf(info, accounts).filterIsInstance<Result.Error<DataError>>()
            when {
                errors.any { it.error == DataError.NetworkError.UNAUTHORIZED } ->
                    Result.Error(DataError.NetworkError.UNAUTHORIZED)
                errors.size == 2 -> errors.first()
                else -> {
                    val user = (info as? Result.Success)?.data
                    Result.Success(
                        Profile(
                            fullName = user?.fullName?.takeIf { it.isNotBlank() },
                            email = user?.emails?.firstOrNull { it.isNotBlank() },
                            connectedBanks = (accounts as? Result.Success)?.data
                                ?.map { it.provider.displayName }
                                ?.distinct(),
                            memberSince = userPreferencesStorage.observeMemberSinceEpochDay().first()
                                ?.let(LocalDate::ofEpochDay),
                            offlineSince = syncStatus.getOfflineSince(),
                        ),
                    )
                }
            }
        }
    }
}
