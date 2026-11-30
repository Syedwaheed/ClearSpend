package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.AmountCheck
import com.edu.feature.payments.domain.model.AmountStatus
import java.math.BigDecimal

/**
 * Checks what the user typed against the account (DESIGN_SPEC §5, step 2):
 * OK when it is at most `available`, OVERDRAFT (amber, still allowed) when it
 * dips into the arranged overdraft, OVER_LIMIT when it is more than
 * `available + overdraft` (the Continue button is disabled).
 */
class ValidateAmountUseCase {

    operator fun invoke(input: String, available: BigDecimal, overdraft: BigDecimal): AmountCheck {
        val amount = input.trim().toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
            ?: return AmountCheck(AmountStatus.INVALID)
        val headroom = overdraft.max(BigDecimal.ZERO)
        val limit = available + headroom
        return when {
            amount <= available -> AmountCheck(AmountStatus.OK, amount)
            amount <= limit -> AmountCheck(
                status = AmountStatus.OVERDRAFT,
                amount = amount,
                overdraftUsed = amount - available.max(BigDecimal.ZERO),
            )
            else -> AmountCheck(AmountStatus.OVER_LIMIT, amount, overLimitBy = amount - limit)
        }
    }
}
