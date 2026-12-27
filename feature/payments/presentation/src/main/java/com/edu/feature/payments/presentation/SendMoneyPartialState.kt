package com.edu.feature.payments.presentation

import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.presentation.model.AmountCheckUi
import com.edu.feature.payments.presentation.model.ConfirmationUi
import com.edu.feature.payments.presentation.model.FromAccountUi
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeErrorsUi
import com.edu.feature.payments.presentation.model.PayeeUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.PaymentSuccessUi
import com.edu.feature.payments.presentation.model.SendMoneyLoadStatus
import com.edu.feature.payments.presentation.model.SendMoneyStep

/** One result from `handleAction`, named after what changed. Holds UI models only. */
sealed interface SendMoneyPartialState {
    data class LoadStatusChanged(val status: SendMoneyLoadStatus) : SendMoneyPartialState
    data class AccountsLoaded(val accounts: List<FromAccountUi>) : SendMoneyPartialState
    data class RecentPayeesLoaded(val payees: List<PayeeUi>) : SendMoneyPartialState
    data class SimulationOptionsLoaded(val options: List<SimulatedOutcome>) : SendMoneyPartialState
    data class SimulationChanged(val outcome: SimulatedOutcome?) : SendMoneyPartialState

    data object AccountPickerToggled : SendMoneyPartialState
    data class AccountSelected(val accountId: String) : SendMoneyPartialState
    data class PayeePicked(val name: String, val sortCode: String, val accountNumber: String, val bankName: String?) : SendMoneyPartialState
    data object PayeeCleared : SendMoneyPartialState
    data class PayeeNameChanged(val value: String) : SendMoneyPartialState
    data class SortCodeChanged(val value: String, val bankName: String?) : SendMoneyPartialState
    data class AccountNumberChanged(val value: String) : SendMoneyPartialState
    data class ReferenceChanged(val value: String) : SendMoneyPartialState
    data class SaveAsPayeeChanged(val save: Boolean) : SendMoneyPartialState
    data class PayeeChecked(val check: PayeeCheckUi) : SendMoneyPartialState
    data class PayeeErrorsShown(val errors: PayeeErrorsUi) : SendMoneyPartialState

    data class AmountUpdated(val input: String, val check: AmountCheckUi) : SendMoneyPartialState
    data class StepChanged(val step: SendMoneyStep) : SendMoneyPartialState
    data class ConfirmationReady(val confirmation: ConfirmationUi) : SendMoneyPartialState

    data class IdempotencyKeyAssigned(val key: String) : SendMoneyPartialState
    data class SubmittingChanged(val isSubmitting: Boolean) : SendMoneyPartialState
    data class PaymentCreated(val paymentId: String, val status: String, val progress: PaymentProgressUi) : SendMoneyPartialState
    data class ProgressUpdated(val status: String, val progress: PaymentProgressUi) : SendMoneyPartialState
    data class PollingStalled(val timedOut: Boolean) : SendMoneyPartialState
    data object PollingResumed : SendMoneyPartialState
    data class PaymentSucceeded(val status: String, val success: PaymentSuccessUi) : SendMoneyPartialState
    data class PaymentFailed(val failure: PaymentFailureUi) : SendMoneyPartialState

    /** Back from a failure: go to [step] and forget the failed attempt. */
    data class AttemptAbandoned(val step: SendMoneyStep) : SendMoneyPartialState

    /** "Send Another": empty form, keep accounts and recents. */
    data object FormReset : SendMoneyPartialState
}
