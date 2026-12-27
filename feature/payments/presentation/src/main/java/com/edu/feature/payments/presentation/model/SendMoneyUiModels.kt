package com.edu.feature.payments.presentation.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** The six steps of the Send Money sheet (DESIGN_SPEC §5). */
enum class SendMoneyStep {
    PAYEE,
    AMOUNT,
    CONFIRM,
    AUTHORISING,
    SUCCESS,
    FAILURE,
}

/** What the sheet is showing while it loads the accounts to send from. */
enum class SendMoneyLoadStatus {
    LOADING,
    CONTENT,
    EMPTY,
    ERROR,
}

/** A TRANSACTION account the money can come from (screen 27). All values are display-ready. */
@Parcelize
data class FromAccountUi(
    val accountId: String,
    val displayName: String,
    val providerName: String,
    val initial: String,
    val colorArgb: Int,
    val sortCodeText: String,
    val maskedNumberText: String,
    val availableText: String,
    val overdraftText: String,
) : Parcelable

/** A recent or saved payee avatar (screens 24-27). Bank details are null for payees derived from transactions. */
@Parcelize
data class PayeeUi(
    val key: String,
    val name: String,
    val initial: String,
    val colorArgb: Int,
    val sortCode: String?,
    val accountNumber: String?,
) : Parcelable

enum class PayeeCheckKind {
    NONE,
    MATCH,
    CLOSE_MATCH,
    UNVERIFIED,
}

/** The Confirmation of Payee card under the name field (screens 25, 26). */
@Parcelize
data class PayeeCheckUi(
    val kind: PayeeCheckKind = PayeeCheckKind.NONE,
    val title: String = "",
    val message: String = "",
) : Parcelable

/** Which of the payee fields are wrong, shown after Continue is tapped with bad details. */
@Parcelize
data class PayeeErrorsUi(
    val name: Boolean = false,
    val sortCode: Boolean = false,
    val accountNumber: Boolean = false,
    val reference: Boolean = false,
) : Parcelable {
    val any: Boolean get() = name || sortCode || accountNumber || reference
}

enum class AmountKind {
    NONE,
    OK,
    OVERDRAFT,
    OVER_LIMIT,
}

/** The amber / red note under the balance panel (screens 29, 30) and the button label. */
@Parcelize
data class AmountCheckUi(
    val kind: AmountKind = AmountKind.NONE,
    val message: String = "",
    val canContinue: Boolean = false,
    val continueLabel: String = "Continue",
) : Parcelable

/** Screen 31 summary. */
@Parcelize
data class ConfirmationUi(
    val amountText: String = "",
    val payeeName: String = "",
    val sortCodeText: String = "",
    val accountNumberText: String = "",
    val referenceText: String = "",
    val fromAccountName: String = "",
    val approveLabel: String = "",
) : Parcelable

enum class TimelineStepState {
    DONE,
    CURRENT,
    PENDING,
}

@Parcelize
data class TimelineStepUi(
    val title: String,
    /** The API status this step stands for, e.g. `authorizing`, shown in mono. */
    val code: String,
    val state: TimelineStepState,
) : Parcelable

/** Screens 32 and 33: spinner, headline and the status timeline. */
@Parcelize
data class PaymentProgressUi(
    val title: String = "",
    val body: String = "",
    val steps: List<TimelineStepUi> = emptyList(),
    /** Polling gave up; the screen offers "Check again". */
    val isStalled: Boolean = false,
    /** Polling ran out of time rather than losing the connection. */
    val isSlow: Boolean = false,
) : Parcelable

/** Screen 34. */
@Parcelize
data class PaymentSuccessUi(
    val title: String = "",
    val subtitle: String = "",
    val statusText: String = "",
    val fromAccountName: String = "",
    /** Null when the balance could not be re-fetched; the row is hidden. */
    val newBalanceText: String? = null,
    val paymentId: String = "",
) : Parcelable

enum class FailureTone {
    ERROR,
    WARNING,
}

/** Screens 35-38. [primaryTarget] is the step the primary button goes back to. */
@Parcelize
data class PaymentFailureUi(
    val tone: FailureTone = FailureTone.ERROR,
    val title: String = "",
    val body: String = "",
    val stage: String = "",
    val reason: String = "",
    val primaryLabel: String = "",
    val primaryTarget: SendMoneyStep = SendMoneyStep.CONFIRM,
    val secondaryLabel: String = "",
    /** True when the secondary button opens support instead of just closing the sheet. */
    val secondaryIsSupport: Boolean = false,
) : Parcelable
