package com.edu.feature.payments.presentation.sdk

import android.content.Context
import com.edu.feature.payments.presentation.AuthorisationOutcome
import com.truelayer.payments.core.domain.configuration.Environment
import com.truelayer.payments.ui.TrueLayerUI
import com.truelayer.payments.ui.screens.processor.ProcessorContext
import com.truelayer.payments.ui.screens.processor.ProcessorResult
import timber.log.Timber

/**
 * Glue to the TrueLayer Android payments SDK (`com.truelayer.payments:ui`),
 * which authorises a v3 payment from its `id` + `resource_token`.
 */
object TrueLayerPaymentsSdk {

    /**
     * Where the bank sends the user back to. The backend's TRUELAYER_RETURN_URI. Must be registered as an allowed
     * redirect URI in TrueLayer Console; :app's manifest routes it to the SDK.
     */
    const val REDIRECT_URI = "clearspend://payment-result"

    /** Call once from `Application.onCreate`. Safe to call again; failures are logged, never thrown. */
    fun initialise(context: Context, sandbox: Boolean) {
        try {
            TrueLayerUI.init(context) {
                environment = if (sandbox) Environment.SANDBOX else Environment.PRODUCTION
            }
        } catch (e: Exception) {
            Timber.w(e, "TrueLayer payments SDK could not be initialised")
        }
    }

    fun contextFor(paymentId: String, resourceToken: String): ProcessorContext =
        ProcessorContext.PaymentContext(id = paymentId, resourceToken = resourceToken, redirectUri = REDIRECT_URI)

    fun outcomeOf(result: ProcessorResult): AuthorisationOutcome = when (result) {
        is ProcessorResult.Successful -> AuthorisationOutcome.COMPLETED
        is ProcessorResult.Failure -> when (result.reason) {
            ProcessorResult.FailureReason.UserAborted,
            ProcessorResult.FailureReason.UserAbortedProviderTemporarilyUnavailable,
            ProcessorResult.FailureReason.UserAbortedFailedToNotifyBackend,
            ProcessorResult.FailureReason.UserAbortedProviderTemporarilyUnavailableFailedToNotifyBackend,
            -> AuthorisationOutcome.CANCELLED
            // The payment itself failed (or timed out): the next poll reports the real failure_reason.
            ProcessorResult.FailureReason.PaymentFailed,
            ProcessorResult.FailureReason.WaitAbandoned,
            ProcessorResult.FailureReason.WaitTokenExpired,
            -> AuthorisationOutcome.COMPLETED
            else -> AuthorisationOutcome.FAILED
        }
        else -> AuthorisationOutcome.FAILED
    }
}
