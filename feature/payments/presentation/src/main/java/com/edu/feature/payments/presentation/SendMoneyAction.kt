package com.edu.feature.payments.presentation

import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.presentation.model.PayeeUi
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result

/** How the TrueLayer SDK closed (the screen turns the SDK's own result type into this). */
enum class AuthorisationOutcome {
    /** The user approved; the payment moves on by itself and polling tracks it. */
    COMPLETED,

    /** The user backed out of the SDK. */
    CANCELLED,

    /** The SDK could not run (no internet, bad token…). */
    FAILED,
}

sealed interface SendMoneyAction {
    data object LoadData : SendMoneyAction
    data object RetryClicked : SendMoneyAction
    data object CloseClicked : SendMoneyAction
    data object BackClicked : SendMoneyAction

    // Step 1
    data object AccountPickerToggled : SendMoneyAction
    data class AccountSelected(val accountId: String) : SendMoneyAction
    data class RecentPayeeSelected(val payee: PayeeUi) : SendMoneyAction
    data object NewPayeeClicked : SendMoneyAction
    data class PayeeNameChanged(val value: String) : SendMoneyAction
    data class SortCodeChanged(val value: String) : SendMoneyAction
    data class AccountNumberChanged(val value: String) : SendMoneyAction
    data class ReferenceChanged(val value: String) : SendMoneyAction
    data class SaveAsPayeeChanged(val save: Boolean) : SendMoneyAction
    data object PayeeContinueClicked : SendMoneyAction

    // Step 2
    data class AmountChanged(val value: String) : SendMoneyAction
    data class QuickAmountClicked(val value: String) : SendMoneyAction
    data object AmountContinueClicked : SendMoneyAction

    // Step 3
    data class SimulationSelected(val outcome: SimulatedOutcome?) : SendMoneyAction
    data object ApproveClicked : SendMoneyAction

    // Step 4
    data class AuthorisationFinished(val outcome: AuthorisationOutcome) : SendMoneyAction
    data object CheckAgainClicked : SendMoneyAction

    /** Internal: one result from polling `GET /v3/payments/{id}`. */
    data class StatusReceived(val result: Result<PaymentStatusUpdate, DataError>) : SendMoneyAction

    /** Internal: first action after a process-death restore. */
    data object Restored : SendMoneyAction

    // Steps 5-6
    data object ViewTransactionClicked : SendMoneyAction
    data object SendAnotherClicked : SendMoneyAction
    data object BackToHomeClicked : SendMoneyAction
    data object FailurePrimaryClicked : SendMoneyAction
    data object FailureSecondaryClicked : SendMoneyAction
}
