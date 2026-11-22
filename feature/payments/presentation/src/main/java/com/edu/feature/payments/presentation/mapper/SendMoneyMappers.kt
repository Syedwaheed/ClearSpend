package com.edu.feature.payments.presentation.mapper

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.presentation.ui.mapper.UiMapper
import com.edu.feature.payments.domain.model.AmountCheck
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.usecase.SubmitPaymentCommand
import com.edu.feature.payments.presentation.model.AmountCheckUi
import com.edu.feature.payments.presentation.model.ConfirmationUi
import com.edu.feature.payments.presentation.model.FromAccountUi
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.PaymentSuccessUi
import java.math.BigDecimal

/** [bankName] is the bank the sort code belongs to, when known. */
data class PayeeCheckInput(val check: PayeeCheck, val bankName: String?)

data class ConfirmationInput(val draft: SubmitPaymentCommand, val account: AccountWithBalance)

data class SuccessInput(
    val amount: BigDecimal,
    val payeeName: String,
    val account: Account,
    val status: PaymentStatus,
    /** Re-fetched after the payment; null when that failed. */
    val newBalance: Balance?,
    val paymentId: String,
)

data class FailureInput(val kind: PaymentFailureKind, val stage: String?, val reason: String?)

interface FromAccountUiMapper : UiMapper<AccountWithBalance, FromAccountUi>
interface PayeeUiMapper : UiMapper<Payee, PayeeUi>
interface PayeeCheckUiMapper : UiMapper<PayeeCheckInput, PayeeCheckUi>
interface AmountCheckUiMapper : UiMapper<AmountCheck, AmountCheckUi>
interface ConfirmationUiMapper : UiMapper<ConfirmationInput, ConfirmationUi>
interface PaymentProgressUiMapper : UiMapper<PaymentStatus, PaymentProgressUi>
interface PaymentSuccessUiMapper : UiMapper<SuccessInput, PaymentSuccessUi>
interface PaymentFailureUiMapper : UiMapper<FailureInput, PaymentFailureUi>
