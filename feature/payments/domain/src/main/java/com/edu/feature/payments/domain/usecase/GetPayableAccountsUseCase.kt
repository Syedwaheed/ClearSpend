package com.edu.feature.payments.domain.usecase

import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.usecase.GetAccountsWithBalancesUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result

/**
 * The accounts money can be sent from: TRANSACTION accounts only (DESIGN_SPEC
 * §5, step 1), and only those whose balance loaded, since the amount checks
 * need `available` and `overdraft`.
 */
class GetPayableAccountsUseCase(
    private val getAccountsWithBalances: GetAccountsWithBalancesUseCase,
) {
    suspend operator fun invoke(): Result<List<AccountWithBalance>, DataError> =
        when (val result = getAccountsWithBalances()) {
            is Result.Error -> result
            is Result.Success -> Result.Success(
                result.data.filter { it.account.accountType == AccountType.TRANSACTION && it.balance != null },
            )
        }
}
