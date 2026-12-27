package com.edu.feature.payments.domain.usecase

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.domain.model.Provider
import com.edu.core.domain.repository.WalletRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import java.time.Clock

/**
 * What money can be sent from: the ClearSpend wallet, as a single account with no overdraft.
 * The amount checks and the "From" card then work on it exactly as they did on a bank account.
 */
class GetPayableAccountsUseCase(
    private val walletRepository: WalletRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): Result<List<AccountWithBalance>, DataError> =
        when (val result = walletRepository.getWallet()) {
            is Result.Error -> result
            is Result.Success -> {
                val wallet = result.data
                Result.Success(
                    listOf(
                        AccountWithBalance(
                            account = Account(
                                accountId = wallet.walletId,
                                accountType = AccountType.TRANSACTION,
                                displayName = WALLET_NAME,
                                currency = wallet.currency,
                                provider = Provider(providerId = PROVIDER_ID, displayName = PROVIDER_NAME),
                                accountNumber = AccountNumber(),
                            ),
                            balance = Balance(
                                accountId = wallet.walletId,
                                available = wallet.available,
                                current = wallet.current,
                                currency = wallet.currency,
                                updateTimestamp = clock.instant(),
                            ),
                        ),
                    ),
                )
            }
        }

    private companion object {
        const val WALLET_NAME = "ClearSpend Wallet"
        const val PROVIDER_ID = "clearspend"
        const val PROVIDER_NAME = "ClearSpend"
    }
}
