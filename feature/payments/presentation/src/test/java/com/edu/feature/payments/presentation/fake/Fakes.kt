package com.edu.feature.payments.presentation.fake

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.domain.model.Provider
import com.edu.feature.payments.domain.model.AmountCheck
import com.edu.feature.payments.domain.model.AmountStatus
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider
import com.edu.feature.payments.domain.repository.PaymentSimulator
import com.edu.feature.payments.presentation.mapper.AmountCheckUiMapper
import com.edu.feature.payments.presentation.mapper.ConfirmationInput
import com.edu.feature.payments.presentation.mapper.ConfirmationUiMapper
import com.edu.feature.payments.presentation.mapper.FailureInput
import com.edu.feature.payments.presentation.mapper.FromAccountUiMapper
import com.edu.feature.payments.presentation.mapper.PayeeCheckInput
import com.edu.feature.payments.presentation.mapper.PayeeCheckUiMapper
import com.edu.feature.payments.presentation.mapper.PayeeUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentFailureUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentProgressUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentSuccessUiMapper
import com.edu.feature.payments.presentation.mapper.SuccessInput
import com.edu.feature.payments.presentation.model.AmountCheckUi
import com.edu.feature.payments.presentation.model.AmountKind
import com.edu.feature.payments.presentation.model.ConfirmationUi
import com.edu.feature.payments.presentation.model.FromAccountUi
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.PaymentSuccessUi
import com.edu.feature.payments.presentation.model.SendMoneyStep
import java.math.BigDecimal
import java.time.Instant

fun accountWithBalance(id: String = "acc-1", available: String = "44.01", overdraft: String = "100.00") = AccountWithBalance(
    Account(id, AccountType.TRANSACTION, "Account $id", provider = Provider("mock", "Monzo"), accountNumber = AccountNumber(sortCode = "012131", number = "00000000")),
    Balance(id, BigDecimal(available), BigDecimal("2.00"), BigDecimal(overdraft), updateTimestamp = Instant.EPOCH),
)

fun fakeFromAccountUi(id: String = "acc-1") = FromAccountUi(id, "Account $id", "Monzo", "M", 0, "01-21-31", "•••• 0000", "£44.01", "£100.00")

class FakeFromAccountUiMapper : FromAccountUiMapper {
    override fun map(domain: AccountWithBalance) = fakeFromAccountUi(domain.account.accountId)
}

class FakePayeeUiMapper : PayeeUiMapper {
    override fun map(domain: Payee) = PayeeUi(domain.name, domain.name, domain.name.take(1), 0, domain.sortCode, domain.accountNumber)
}

class FakePayeeCheckUiMapper : PayeeCheckUiMapper {
    override fun map(domain: PayeeCheckInput) = PayeeCheckUi(
        kind = when (domain.check.status) {
            PayeeCheckStatus.MATCH -> PayeeCheckKind.MATCH
            PayeeCheckStatus.CLOSE_MATCH -> PayeeCheckKind.CLOSE_MATCH
            PayeeCheckStatus.UNVERIFIED -> PayeeCheckKind.UNVERIFIED
        },
        title = domain.check.status.name,
        message = domain.bankName.orEmpty(),
    )
}

class FakeAmountCheckUiMapper : AmountCheckUiMapper {
    override fun map(domain: AmountCheck) = AmountCheckUi(
        kind = when (domain.status) {
            AmountStatus.INVALID -> AmountKind.NONE
            AmountStatus.OK -> AmountKind.OK
            AmountStatus.OVERDRAFT -> AmountKind.OVERDRAFT
            AmountStatus.OVER_LIMIT -> AmountKind.OVER_LIMIT
        },
        message = domain.status.name,
        canContinue = domain.canContinue,
    )
}

class FakeConfirmationUiMapper : ConfirmationUiMapper {
    override fun map(domain: ConfirmationInput) = ConfirmationUi(
        amountText = domain.draft.amount.toPlainString(),
        payeeName = domain.draft.beneficiaryName,
        approveLabel = "Approve in ${domain.account.account.provider.displayName}",
    )
}

class FakePaymentProgressUiMapper : PaymentProgressUiMapper {
    override fun map(domain: PaymentStatus) = PaymentProgressUi(title = domain.name)
}

class FakePaymentSuccessUiMapper : PaymentSuccessUiMapper {
    override fun map(domain: SuccessInput) = PaymentSuccessUi(
        title = domain.amount.toPlainString(),
        subtitle = domain.payeeName,
        statusText = domain.status.name,
        newBalanceText = domain.newBalance?.available?.toPlainString(),
        paymentId = domain.paymentId,
    )
}

class FakePaymentFailureUiMapper : PaymentFailureUiMapper {
    override fun map(domain: FailureInput) = PaymentFailureUi(
        title = domain.kind.name,
        stage = domain.stage.orEmpty(),
        reason = domain.reason.orEmpty(),
        primaryTarget = when (domain.kind) {
            PaymentFailureKind.INSUFFICIENT_FUNDS -> SendMoneyStep.AMOUNT
            PaymentFailureKind.CANCELED, PaymentFailureKind.BANK_DECLINED -> SendMoneyStep.CONFIRM
            PaymentFailureKind.INVALID_DETAILS -> SendMoneyStep.PAYEE
        },
        secondaryIsSupport = domain.kind == PaymentFailureKind.BANK_DECLINED,
    )
}

class FakeIdempotencyKeyProvider : IdempotencyKeyProvider {
    var generated = 0
    override fun generate(): String = "key-${++generated}"
}

class FakePaymentSimulator(override val isAvailable: Boolean = false) : PaymentSimulator {
    var last: SimulatedOutcome? = null
    override fun simulate(outcome: SimulatedOutcome?) {
        last = outcome
    }
}
