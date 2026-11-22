package com.edu.feature.payments.presentation

import com.edu.core.presentation.ui.UiText

/** One-off events; not part of the restorable state. */
sealed interface SendMoneyEffect {
    data object Close : SendMoneyEffect
    data object NavigateToTransactions : SendMoneyEffect
    data object NavigateToHome : SendMoneyEffect
    data object NavigateToConnectBank : SendMoneyEffect

    /** Open the TrueLayer SDK so the user can approve the payment. */
    data class LaunchAuthorisation(val paymentId: String, val resourceToken: String) : SendMoneyEffect

    /** Open an email to support, quoting [paymentId] when there is one. */
    data class OpenSupport(val paymentId: String?) : SendMoneyEffect

    data class ShowMessage(val message: UiText) : SendMoneyEffect
}
