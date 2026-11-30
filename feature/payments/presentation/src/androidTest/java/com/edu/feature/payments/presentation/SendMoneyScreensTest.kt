package com.edu.feature.payments.presentation

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.edu.core.presentation.designsystem.ClearSpendTheme
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.presentation.model.AmountCheckUi
import com.edu.feature.payments.presentation.model.AmountKind
import com.edu.feature.payments.presentation.model.ConfirmationUi
import com.edu.feature.payments.presentation.model.FailureTone
import com.edu.feature.payments.presentation.model.FromAccountUi
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.PaymentSuccessUi
import com.edu.feature.payments.presentation.model.SendMoneyLoadStatus
import com.edu.feature.payments.presentation.model.SendMoneyStep
import com.edu.feature.payments.presentation.model.TimelineStepState
import com.edu.feature.payments.presentation.model.TimelineStepUi
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Renders every Send Money state (screens 24-38) with the real composables and
 * saves a PNG of each to the app's external files dir for side-by-side
 * comparison with designs/screens. All values are test fixtures.
 */
class SendMoneyScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private val blue = 0xFF2D6EF5.toInt()
    private val account = FromAccountUi("acc-1", "Transaction Account 1", "Monzo", "M", blue, "01-21-31", "•••• 0000", "£44.01", "£100.00")
    private val second = FromAccountUi("acc-2", "Waheed Consulting Ltd", "Monzo", "W", 0xFF00A886.toInt(), "04-06-68", "•••• 4471", "£3,280.75", "£0.00")
    private val payees = listOf(
        PayeeUi("john", "John", "J", blue, null, null),
        PayeeUi("sarah", "Sarah", "S", 0xFF00A886.toInt(), null, null),
        PayeeUi("waheed", "Waheed", "W", 0xFF7A4FD8.toInt(), null, null),
        PayeeUi("mum", "Mum", "M", 0xFFFF9F6B.toInt(), null, null),
    )
    private val base = SendMoneyUiState(
        loadStatus = SendMoneyLoadStatus.CONTENT,
        accounts = listOf(account, second),
        selectedAccountId = "acc-1",
        recentPayees = payees,
    )
    private val filled = base.copy(
        payeeName = "Mr John Smith", sortCode = "04-06-68", accountNumber = "00000000", reference = "Rent June", bankName = "Monzo",
    )
    private val amount = filled.copy(step = SendMoneyStep.AMOUNT)
    private val timeline = listOf(
        "Payment created" to "authorization_required",
        "Approving in your bank app" to "authorizing",
        "Approved by you" to "authorized",
        "Sent over Faster Payments" to "executed",
    )

    private fun progress(done: Int, title: String, body: String) = PaymentProgressUi(
        title = title,
        body = body,
        steps = timeline.mapIndexed { i, (t, c) ->
            TimelineStepUi(t, c, if (i < done) TimelineStepState.DONE else if (i == done) TimelineStepState.CURRENT else TimelineStepState.PENDING)
        },
    )

    private fun failure(tone: FailureTone, title: String, body: String, stage: String, reason: String, primary: String, secondary: String) =
        PaymentFailureUi(tone, title, body, stage, reason, primary, SendMoneyStep.CONFIRM, secondary)

    private fun shot(name: String, state: SendMoneyUiState, expectText: String) {
        rule.setContent { ClearSpendTheme { SendMoneyContent(state = state, onAction = {}) } }
        rule.onNodeWithText(expectText).assertIsDisplayed()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)!!
        File(dir, "send-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun s24_payeeEmpty() = shot("24", base, "Send Money")

    @Test fun s25_payeeVerified() = shot(
        "25",
        filled.copy(payeeCheck = PayeeCheckUi(PayeeCheckKind.MATCH, "Name matches the account", "Confirmation of Payee verified with Monzo.")),
        "Name matches the account",
    )

    @Test fun s26_payeeCloseMatch() = shot(
        "26",
        filled.copy(
            payeeName = "John Smyth",
            payeeCheck = PayeeCheckUi(PayeeCheckKind.CLOSE_MATCH, "Close match — check the name", "The account is held by Mr John Smith. Sending to a mismatched name is not protected."),
        ),
        "Close match — check the name",
    )

    @Test fun s27_fromAccountPicker() = shot("27", base.copy(isAccountPickerOpen = true), "Waheed Consulting Ltd")

    @Test fun s28_amountOk() = shot(
        "28", amount.copy(amountInput = "20", amountCheck = AmountCheckUi(AmountKind.OK, canContinue = true)), "How much?",
    )

    @Test fun s29_amountOverdraft() = shot(
        "29",
        amount.copy(
            amountInput = "80",
            amountCheck = AmountCheckUi(AmountKind.OVERDRAFT, "This dips £35.99 into your arranged overdraft. Interest may apply.", canContinue = true),
        ),
        "This dips £35.99 into your arranged overdraft. Interest may apply.",
    )

    @Test fun s30_amountOverLimit() = shot(
        "30",
        amount.copy(
            amountInput = "200",
            amountCheck = AmountCheckUi(AmountKind.OVER_LIMIT, "Over your limit by £55.99. Your bank would reject this payment.", false, "Amount too high"),
        ),
        "Amount too high",
    )

    @Test fun s31_confirm() = shot(
        "31",
        amount.copy(
            step = SendMoneyStep.CONFIRM,
            confirmation = ConfirmationUi("£20.00", "Mr John Smith", "04-06-68", "00000000", "Rent June", "Transaction Account 1", "Approve in Monzo"),
            simulationOptions = SimulatedOutcome.entries,
        ),
        "Approve in Monzo",
    )

    @Test fun s32_authorising() = shot(
        "32",
        amount.copy(
            step = SendMoneyStep.AUTHORISING,
            progress = progress(1, "Approving in your bank app", "Approve the payment in your banking app — we'll pick it up automatically."),
        ),
        "Approve the payment in your banking app — we'll pick it up automatically.",
    )

    @Test fun s33_executing() = shot(
        "33",
        amount.copy(step = SendMoneyStep.AUTHORISING, progress = progress(3, "Sent over Faster Payments", "Almost there, no need to do anything else.")),
        "Almost there, no need to do anything else.",
    )

    @Test fun s34_success() = shot(
        "34",
        amount.copy(
            step = SendMoneyStep.SUCCESS,
            success = PaymentSuccessUi("£20.00 on its way", "to Mr John Smith", "Executed · settling", "Transaction Account 1", "£24.01", "pay_20a4f7c2e9b81d"),
        ),
        "£20.00 on its way",
    )

    @Test fun s35_insufficientFunds() = shot(
        "35",
        amount.copy(
            step = SendMoneyStep.FAILURE,
            failure = failure(FailureTone.ERROR, "Not enough money", "Your bank declined the payment because the balance was too low when it ran.", "authorization_required", "insufficient_funds", "Change amount", "Close"),
        ),
        "Not enough money",
    )

    @Test fun s36_canceled() = shot(
        "36",
        amount.copy(
            step = SendMoneyStep.FAILURE,
            failure = failure(FailureTone.WARNING, "You cancelled it", "The approval was dismissed in your banking app, so nothing was sent.", "authorizing", "canceled", "Try again", "Close"),
        ),
        "You cancelled it",
    )

    @Test fun s37_invalidDetails() = shot(
        "37",
        amount.copy(
            step = SendMoneyStep.FAILURE,
            failure = failure(FailureTone.ERROR, "Those details didn't work", "The receiving bank rejected the sort code and account number combination.", "authorization_required", "invalid_account_details", "Fix payee details", "Close"),
        ),
        "Those details didn't work",
    )

    @Test fun s38_providerRejected() = shot(
        "38",
        amount.copy(
            step = SendMoneyStep.FAILURE,
            failure = failure(FailureTone.ERROR, "Your bank declined it", "The payment was blocked by your bank, usually a security or limit check. Contacting them is the fastest fix.", "authorized", "provider_rejected", "Try again", "Contact support"),
        ),
        "Your bank declined it",
    )

    @Test fun loading_rendersWithoutContent() {
        rule.setContent { ClearSpendTheme { SendMoneyContent(state = SendMoneyUiState(), onAction = {}) } }
        rule.onNodeWithText("Send Money").assertDoesNotExist()
    }
}
