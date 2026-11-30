package com.edu.feature.payments.presentation

import android.os.Parcelable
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
import kotlinx.parcelize.Parcelize

/**
 * One state for all six steps. It holds everything a payment in progress
 * needs ([step], the form, [paymentId], [idempotencyKey], [paymentStatus]) so
 * `UiStateMachine` restores the sheet exactly where it was after process death.
 * Never holds domain models; [SimulatedOutcome] is a plain enum used by the
 * debug-only failure chips.
 */
@Parcelize
data class SendMoneyUiState(
    val step: SendMoneyStep = SendMoneyStep.PAYEE,
    val loadStatus: SendMoneyLoadStatus = SendMoneyLoadStatus.LOADING,

    // Step 1: payee
    val accounts: List<FromAccountUi> = emptyList(),
    val selectedAccountId: String? = null,
    val isAccountPickerOpen: Boolean = false,
    val recentPayees: List<PayeeUi> = emptyList(),
    val payeeName: String = "",
    /** Dashed `00-00-00` text as typed. */
    val sortCode: String = "",
    val accountNumber: String = "",
    val reference: String = "",
    val saveAsPayee: Boolean = true,
    val payeeCheck: PayeeCheckUi = PayeeCheckUi(),
    /** Bank that owns the sort code; null hides the "Sort code belongs to" line. */
    val bankName: String? = null,
    val payeeErrors: PayeeErrorsUi = PayeeErrorsUi(),

    // Step 2: amount, as typed ("20", "20.5")
    val amountInput: String = "",
    val amountCheck: AmountCheckUi = AmountCheckUi(),

    // Step 3: confirm
    val confirmation: ConfirmationUi = ConfirmationUi(),
    val isSubmitting: Boolean = false,

    // Steps 4-6: the payment
    val paymentId: String? = null,
    /** Generated once per attempt and kept for "Try again" after a network failure. */
    val idempotencyKey: String? = null,
    /** Raw v3 status, e.g. `authorizing`. */
    val paymentStatus: String? = null,
    val progress: PaymentProgressUi = PaymentProgressUi(),
    val success: PaymentSuccessUi = PaymentSuccessUi(),
    val failure: PaymentFailureUi = PaymentFailureUi(),

    // Debug builds with the fake only (screen 31 chips); empty everywhere else.
    val simulationOptions: List<SimulatedOutcome> = emptyList(),
    val selectedSimulation: SimulatedOutcome? = null,
) : Parcelable
