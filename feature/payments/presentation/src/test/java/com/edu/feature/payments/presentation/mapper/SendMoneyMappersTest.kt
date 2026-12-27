package com.edu.feature.payments.presentation.mapper

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.domain.model.Provider
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import com.edu.core.presentation.ui.formatter.IbanFormatterImpl
import com.edu.feature.payments.domain.model.AmountCheck
import com.edu.feature.payments.domain.model.AmountStatus
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.usecase.SubmitPaymentCommand
import com.edu.feature.payments.presentation.model.AmountKind
import com.edu.feature.payments.presentation.model.FailureTone
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.SendMoneyStep
import com.edu.feature.payments.presentation.model.TimelineStepState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.Locale

private val amountFormatter = AmountFormatterImpl(Locale.UK)
private val ibanFormatter = IbanFormatterImpl()

private val account = Account(
    accountId = "acc-1",
    accountType = AccountType.TRANSACTION,
    displayName = "Transaction Account 1",
    provider = Provider("mock", "Monzo"),
    accountNumber = AccountNumber(sortCode = "012131", number = "12340000"),
)
private val balance = Balance("acc-1", BigDecimal("44.01"), BigDecimal("2.00"), BigDecimal("100.00"), updateTimestamp = Instant.EPOCH)

class FromAccountUiMapperImplTest {

    private val mapper = FromAccountUiMapperImpl(amountFormatter, ibanFormatter)

    @Test
    fun `Should format the available balance`() =
        assertEquals("£44.01", mapper.map(AccountWithBalance(account, balance)).availableText)

    @Test
    fun `Should format the overdraft`() =
        assertEquals("£100.00", mapper.map(AccountWithBalance(account, balance)).overdraftText)

    @Test
    fun `Should format sort code and mask the account number`() {
        val ui = mapper.map(AccountWithBalance(account, balance))

        assertEquals("01-21-31" to "•••• 0000", ui.sortCodeText to ui.maskedNumberText)
    }

    @Test
    fun `Should use the provider initial for the avatar`() =
        assertEquals("M", mapper.map(AccountWithBalance(account, balance)).initial)

    @Test
    fun `Should show zero When the balance is missing`() =
        assertEquals("£0.00", mapper.map(AccountWithBalance(account, null)).availableText)
}

class PayeeUiMapperImplTest {

    private val mapper = PayeeUiMapperImpl(ibanFormatter)

    @Test
    fun `Should use the first letter as the avatar`() = assertEquals("J", mapper.map(Payee("john")).initial)

    @Test
    fun `Should give the same payee the same colour every time`() =
        assertEquals(mapper.map(Payee("Sarah")).colorArgb, mapper.map(Payee("Sarah")).colorArgb)

    @Test
    fun `Should format a saved payee's sort code`() =
        assertEquals("04-06-68", mapper.map(Payee("Mum", "040668", "00000000", isSaved = true)).sortCode)

    @Test
    fun `Should leave bank details empty for a payee derived from transactions`() {
        val ui = mapper.map(Payee("John"))

        assertNull(ui.sortCode)
        assertNull(ui.accountNumber)
    }

    @Test
    fun `Should key payees by name and bank details`() =
        assertEquals("mum|040668|00000000", mapper.map(Payee("Mum", "040668", "00000000")).key)

    @Test
    fun `Should fall back to a question mark for an empty name`() = assertEquals("?", mapper.map(Payee("")).initial)
}

class PayeeCheckUiMapperImplTest {

    private val mapper = PayeeCheckUiMapperImpl()

    @Test
    fun `Should say the name matches and which bank verified it`() {
        val ui = mapper.map(PayeeCheckInput(PayeeCheck(PayeeCheckStatus.MATCH), "Monzo"))

        assertEquals(PayeeCheckKind.MATCH to "Confirmation of Payee verified with Monzo.", ui.kind to ui.message)
    }

    @Test
    fun `Should drop the bank When it is unknown`() =
        assertEquals("Confirmation of Payee verified.", mapper.map(PayeeCheckInput(PayeeCheck(PayeeCheckStatus.MATCH), null)).message)

    @Test
    fun `Should name the account holder on a close match`() {
        val ui = mapper.map(PayeeCheckInput(PayeeCheck(PayeeCheckStatus.CLOSE_MATCH, "Mr John Smith"), "Monzo"))

        assertEquals(
            PayeeCheckKind.CLOSE_MATCH to "The account is held by Mr John Smith. Sending to a mismatched name is not protected.",
            ui.kind to ui.message,
        )
    }

    @Test
    fun `Should be grey When the name could not be verified`() =
        assertEquals(PayeeCheckKind.UNVERIFIED, mapper.map(PayeeCheckInput(PayeeCheck.Unverified, null)).kind)
}

class AmountCheckUiMapperImplTest {

    private val mapper = AmountCheckUiMapperImpl(amountFormatter)

    @Test
    fun `Should show nothing and disable Continue When the amount is invalid`() {
        val ui = mapper.map(AmountCheck(AmountStatus.INVALID))

        assertEquals(listOf(AmountKind.NONE, false, "Continue"), listOf(ui.kind, ui.canContinue, ui.continueLabel))
    }

    @Test
    fun `Should allow Continue without a note When the amount is OK`() {
        val ui = mapper.map(AmountCheck(AmountStatus.OK, BigDecimal("20")))

        assertEquals(listOf(AmountKind.OK, true, ""), listOf(ui.kind, ui.canContinue, ui.message))
    }

    @Test
    fun `Should warn how far into the overdraft the amount goes`() {
        val ui = mapper.map(AmountCheck(AmountStatus.OVERDRAFT, BigDecimal("80"), overdraftUsed = BigDecimal("35.99")))

        assertEquals("This dips £35.99 into your arranged overdraft. Interest may apply.", ui.message)
    }

    @Test
    fun `Should still allow Continue When in the overdraft`() =
        assertTrue(mapper.map(AmountCheck(AmountStatus.OVERDRAFT, BigDecimal("80"), overdraftUsed = BigDecimal("35.99"))).canContinue)

    @Test
    fun `Should say how far over the limit the amount is`() {
        val ui = mapper.map(AmountCheck(AmountStatus.OVER_LIMIT, BigDecimal("200"), overLimitBy = BigDecimal("55.99")))

        assertEquals("Over your limit by £55.99. Your bank would reject this payment.", ui.message)
    }

    @Test
    fun `Should disable Continue and relabel it When over the limit`() {
        val ui = mapper.map(AmountCheck(AmountStatus.OVER_LIMIT, BigDecimal("200"), overLimitBy = BigDecimal("55.99")))

        assertEquals(false to "Amount too high", ui.canContinue to ui.continueLabel)
    }
}

class ConfirmationUiMapperImplTest {

    private val mapper = ConfirmationUiMapperImpl(amountFormatter, ibanFormatter)
    private val input = ConfirmationInput(
        SubmitPaymentCommand(BigDecimal("20"), " Mr John Smith ", "04-06-68", "00000000", " Rent June "),
        AccountWithBalance(account, balance),
    )

    @Test
    fun `Should format the amount`() = assertEquals("£20.00", mapper.map(input).amountText)

    @Test
    fun `Should show the payee, sort code, account number and reference`() {
        val ui = mapper.map(input)

        assertEquals(
            listOf("Mr John Smith", "04-06-68", "00000000", "Rent June"),
            listOf(ui.payeeName, ui.sortCodeText, ui.accountNumberText, ui.referenceText),
        )
    }

    @Test
    fun `Should put the amount on the send button`() = assertEquals("Send £20.00", mapper.map(input).approveLabel)

    @Test
    fun `Should name the account the money comes from`() = assertEquals("Transaction Account 1", mapper.map(input).fromAccountName)
}

class PaymentProgressUiMapperImplTest {

    private val mapper = PaymentProgressUiMapperImpl()

    private fun states(status: PaymentStatus) = mapper.map(status).steps.map { it.state }

    @Test
    fun `Should show the payment as processing While it is pending`() =
        assertEquals(
            listOf(TimelineStepState.DONE, TimelineStepState.CURRENT, TimelineStepState.PENDING),
            states(PaymentStatus.AUTHORIZING),
        )

    @Test
    fun `Should show processing done and sending in progress When authorized`() =
        assertEquals(
            listOf(TimelineStepState.DONE, TimelineStepState.DONE, TimelineStepState.CURRENT),
            states(PaymentStatus.AUTHORIZED),
        )

    @Test
    fun `Should show everything done When executed`() = assertTrue(states(PaymentStatus.EXECUTED).all { it == TimelineStepState.DONE })

    @Test
    fun `Should say the payment is processing`() =
        assertEquals("Processing your payment", mapper.map(PaymentStatus.AUTHORIZING).title)

    @Test
    fun `Should never ask the user to approve anything`() =
        assertFalse(
            PaymentStatus.entries.map(mapper::map)
                .flatMap { ui -> listOf(ui.title, ui.body) + ui.steps.map { it.title } }
                .any { it.contains("approv", ignoreCase = true) },
        )

    @Test
    fun `Should print the payout status under each step`() =
        assertEquals(listOf("pending", "authorized", "executed"), mapper.map(PaymentStatus.AUTHORIZING).steps.map { it.code })

    @Test
    fun `Should not be stalled`() = assertFalse(mapper.map(PaymentStatus.AUTHORIZING).isStalled)
}

class PaymentSuccessUiMapperImplTest {

    private val mapper = PaymentSuccessUiMapperImpl(amountFormatter)

    private fun input(status: PaymentStatus = PaymentStatus.EXECUTED, newBalance: Balance? = balance) =
        SuccessInput(BigDecimal("20"), " Mr John Smith ", account.displayName, status, newBalance, "pay_1")

    @Test
    fun `Should say how much is on its way and to whom`() {
        val ui = mapper.map(input())

        assertEquals("£20.00 on its way" to "to Mr John Smith", ui.title to ui.subtitle)
    }

    @Test
    fun `Should say executed and settling When executed`() = assertEquals("Executed · settling", mapper.map(input()).statusText)

    @Test
    fun `Should say settled When settled`() = assertEquals("Settled", mapper.map(input(PaymentStatus.SETTLED)).statusText)

    @Test
    fun `Should show the re-fetched balance`() = assertEquals("£44.01", mapper.map(input()).newBalanceText)

    @Test
    fun `Should hide the balance row When it could not be re-fetched`() = assertNull(mapper.map(input(newBalance = null)).newBalanceText)

    @Test
    fun `Should carry the payment id`() = assertEquals("pay_1", mapper.map(input()).paymentId)
}

class PaymentFailureUiMapperImplTest {

    private val mapper = PaymentFailureUiMapperImpl()

    private fun map(kind: PaymentFailureKind) = mapper.map(FailureInput(kind, "authorizing", "reason_x"))

    @Test
    fun `Should say not enough money and go back to the amount`() {
        val ui = map(PaymentFailureKind.INSUFFICIENT_FUNDS)

        assertEquals(listOf("Not enough money", "Change amount", SendMoneyStep.AMOUNT), listOf(ui.title, ui.primaryLabel, ui.primaryTarget))
    }

    @Test
    fun `Should blame the wallet balance for not enough money`() =
        assertEquals(
            "Your wallet balance was too low for this payment, so it wasn't sent.",
            map(PaymentFailureKind.INSUFFICIENT_FUNDS).body,
        )

    @Test
    fun `Should say you cancelled it, in amber, and go back to confirm`() {
        val ui = map(PaymentFailureKind.CANCELED)

        assertEquals(
            listOf("You cancelled it", FailureTone.WARNING, "Try again", SendMoneyStep.CONFIRM),
            listOf(ui.title, ui.tone, ui.primaryLabel, ui.primaryTarget),
        )
    }

    @Test
    fun `Should say the details didn't work and go back to the payee`() {
        val ui = map(PaymentFailureKind.INVALID_DETAILS)

        assertEquals(listOf("Those details didn't work", "Fix payee details", SendMoneyStep.PAYEE), listOf(ui.title, ui.primaryLabel, ui.primaryTarget))
    }

    @Test
    fun `Should say the bank declined it and offer support`() {
        val ui = map(PaymentFailureKind.BANK_DECLINED)

        assertEquals(listOf("Your bank declined it", "Contact support", true), listOf(ui.title, ui.secondaryLabel, ui.secondaryIsSupport))
    }

    @Test
    fun `Should only offer support for a bank decline`() =
        assertFalse(map(PaymentFailureKind.INSUFFICIENT_FUNDS).secondaryIsSupport)

    @Test
    fun `Should print the failure stage and reason`() =
        assertEquals("authorizing" to "reason_x", map(PaymentFailureKind.CANCELED).let { it.stage to it.reason })

    @Test
    fun `Should print unknown When the API gave no stage or reason`() {
        val ui = mapper.map(FailureInput(PaymentFailureKind.BANK_DECLINED, null, null))

        assertEquals("unknown" to "unknown", ui.stage to ui.reason)
    }
}
