package com.edu.feature.payments.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.asUiText
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee
import com.edu.feature.payments.domain.repository.SavedPayeeRepository
import com.edu.feature.payments.domain.usecase.CheckPayeeUseCase
import com.edu.feature.payments.domain.usecase.GetBankForSortCodeUseCase
import com.edu.feature.payments.domain.usecase.GetIdempotencyKeyUseCase
import com.edu.feature.payments.domain.usecase.GetPayableAccountsUseCase
import com.edu.feature.payments.domain.usecase.GetRecentPayeesUseCase
import com.edu.feature.payments.domain.usecase.MapFailureReasonUseCase
import com.edu.feature.payments.domain.usecase.NormaliseAccountNumberUseCase
import com.edu.feature.payments.domain.usecase.NormaliseSortCodeUseCase
import com.edu.feature.payments.domain.usecase.ObservePaymentStatusUseCase
import com.edu.feature.payments.domain.usecase.SanitiseAmountInputUseCase
import com.edu.feature.payments.domain.usecase.SubmitPaymentCommand
import com.edu.feature.payments.domain.usecase.SubmitPaymentUseCase
import com.edu.feature.payments.domain.usecase.ValidateAmountUseCase
import com.edu.feature.payments.domain.usecase.ValidatePayeeDetailsUseCase
import com.edu.feature.payments.presentation.fake.FakeAmountCheckUiMapper
import com.edu.feature.payments.presentation.fake.FakeConfirmationUiMapper
import com.edu.feature.payments.presentation.fake.FakeFromAccountUiMapper
import com.edu.feature.payments.presentation.fake.FakeIdempotencyKeyProvider
import com.edu.feature.payments.presentation.fake.FakePayeeCheckUiMapper
import com.edu.feature.payments.presentation.fake.FakePayeeUiMapper
import com.edu.feature.payments.presentation.fake.FakePaymentFailureUiMapper
import com.edu.feature.payments.presentation.fake.FakePaymentProgressUiMapper
import com.edu.feature.payments.presentation.fake.FakePaymentSimulator
import com.edu.feature.payments.presentation.fake.FakePaymentSuccessUiMapper
import com.edu.feature.payments.presentation.fake.accountWithBalance
import com.edu.feature.payments.presentation.fake.fakeFromAccountUi
import com.edu.feature.payments.presentation.model.AmountKind
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.SendMoneyLoadStatus
import com.edu.feature.payments.presentation.model.SendMoneyStep
import com.edu.feature.payments.presentation.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class SendMoneyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getPayableAccounts: GetPayableAccountsUseCase = mockk()
    private val getRecentPayees: GetRecentPayeesUseCase = mockk()
    private val savedPayeeRepository: SavedPayeeRepository = mockk(relaxed = true)
    private val confirmationOfPayee: ConfirmationOfPayee = mockk()
    private val submitPayment: SubmitPaymentUseCase = mockk()
    private val observePaymentStatus: ObservePaymentStatusUseCase = mockk()
    private val keyProvider = FakeIdempotencyKeyProvider()
    private val simulator = FakePaymentSimulator()

    private val created = PaymentCreated("pay_1", "tok", PaymentStatus.AUTHORIZATION_REQUIRED, requiresExternalAuthorisation = true)

    @Before
    fun setUp() {
        coEvery { getPayableAccounts() } returns Result.Success(listOf(accountWithBalance("acc-1")))
        coEvery { getRecentPayees("acc-1") } returns listOf(Payee("John"))
        coEvery { confirmationOfPayee.check(any(), any(), any()) } returns PayeeCheck(PayeeCheckStatus.MATCH, "Mr John Smith")
        coEvery { submitPayment(any(), any()) } returns Result.Success(created)
        every { observePaymentStatus("pay_1") } returns flowOf()
        // First load, then the reload after the money has moved.
        coEvery { getPayableAccounts() } returnsMany listOf(
            Result.Success(listOf(accountWithBalance("acc-1"))),
            Result.Success(listOf(accountWithBalance("acc-1", available = "24.01"))),
        )
    }

    private fun createViewModel(
        initialState: SendMoneyUiState = SendMoneyUiState(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        simulator: FakePaymentSimulator = this.simulator,
    ) = SendMoneyViewModel(
        savedStateHandle = savedStateHandle,
        initialState = initialState,
        getPayableAccounts = getPayableAccounts,
        getRecentPayees = getRecentPayees,
        savedPayeeRepository = savedPayeeRepository,
        sanitiseAmountInput = SanitiseAmountInputUseCase(),
        validateAmount = ValidateAmountUseCase(),
        normaliseSortCode = NormaliseSortCodeUseCase(),
        normaliseAccountNumber = NormaliseAccountNumberUseCase(),
        validatePayeeDetails = ValidatePayeeDetailsUseCase(),
        getBankForSortCode = GetBankForSortCodeUseCase(),
        checkPayee = CheckPayeeUseCase(ValidatePayeeDetailsUseCase(), confirmationOfPayee),
        getIdempotencyKey = GetIdempotencyKeyUseCase(keyProvider),
        submitPayment = submitPayment,
        observePaymentStatus = observePaymentStatus,
        mapFailureReason = MapFailureReasonUseCase(),
        paymentSimulator = simulator,
        fromAccountMapper = FakeFromAccountUiMapper(),
        payeeMapper = FakePayeeUiMapper(),
        payeeCheckMapper = FakePayeeCheckUiMapper(),
        amountCheckMapper = FakeAmountCheckUiMapper(),
        confirmationMapper = FakeConfirmationUiMapper(),
        progressMapper = FakePaymentProgressUiMapper(),
        successMapper = FakePaymentSuccessUiMapper(),
        failureMapper = FakePaymentFailureUiMapper(),
    )

    /** Test states (OTOS): each starts the ViewModel at exactly the step it needs. */
    private object States {
        val validPayee = SendMoneyUiState(
            loadStatus = SendMoneyLoadStatus.CONTENT,
            accounts = listOf(fakeFromAccountUi()),
            selectedAccountId = "acc-1",
            payeeName = "Mr John Smith",
            sortCode = "04-06-68",
            accountNumber = "00000000",
            reference = "Rent June",
        )
        val amount = validPayee.copy(step = SendMoneyStep.AMOUNT, amountInput = "20")
        val confirm = amount.copy(step = SendMoneyStep.CONFIRM)
        val authorising = confirm.copy(
            step = SendMoneyStep.AUTHORISING,
            paymentId = "pay_1",
            paymentStatus = "authorizing",
            idempotencyKey = "key-1",
            progress = PaymentProgressUi(title = "AUTHORIZING"),
        )
    }


    // --- Loading -------------------------------------------------------------------

    @Test
    fun `Should show the payable accounts When loaded`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(listOf(fakeFromAccountUi("acc-1")), viewModel.uiState.value.accounts)
    }

    @Test
    fun `Should select the first account When none was selected`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals("acc-1", viewModel.uiState.value.selectedAccountId)
    }

    @Test
    fun `Should show content When the accounts load`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(SendMoneyLoadStatus.CONTENT, viewModel.uiState.value.loadStatus)
    }

    @Test
    fun `Should show recent payees for the selected account`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(listOf("John"), viewModel.uiState.value.recentPayees.map { it.name })
    }

    @Test
    fun `Should show the empty state When there is no account to send from`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Success(emptyList())
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(SendMoneyLoadStatus.EMPTY, viewModel.uiState.value.loadStatus)
    }

    @Test
    fun `Should show the error state When the accounts fail to load`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(SendMoneyLoadStatus.ERROR, viewModel.uiState.value.loadStatus)
    }

    @Test
    fun `Should load again When Try again is tapped`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel()
        advanceUntilIdle()
        coEvery { getPayableAccounts() } returns Result.Success(listOf(accountWithBalance("acc-1")))

        viewModel.onAction(SendMoneyAction.RetryClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyLoadStatus.CONTENT, viewModel.uiState.value.loadStatus)
    }

    @Test
    fun `Should route to Connect Bank When the consent has expired`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)
        val viewModel = createViewModel()

        viewModel.effect.test {
            assertEquals(SendMoneyEffect.NavigateToConnectBank, awaitItem())
        }
    }

    @Test
    fun `Should reload recent payees When another account is picked`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Success(listOf(accountWithBalance("acc-1"), accountWithBalance("acc-2")))
        coEvery { getRecentPayees("acc-2") } returns listOf(Payee("Sarah"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AccountSelected("acc-2"))
        advanceUntilIdle()

        assertEquals(listOf("Sarah"), viewModel.uiState.value.recentPayees.map { it.name })
    }

    @Test
    fun `Should close the account picker When an account is picked`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.AccountPickerToggled)
        viewModel.onAction(SendMoneyAction.AccountSelected("acc-1"))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isAccountPickerOpen)
    }

    // --- Step 1: payee -----------------------------------------------------------

    @Test
    fun `Should format the sort code as it is typed`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.SortCodeChanged("040668"))
        advanceUntilIdle()

        assertEquals("04-06-68", viewModel.uiState.value.sortCode)
    }

    @Test
    fun `Should name the bank When the sort code is known`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.SortCodeChanged("040004"))
        advanceUntilIdle()

        assertEquals("Monzo", viewModel.uiState.value.bankName)
    }

    @Test
    fun `Should hide the bank When the sort code is unknown`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.SortCodeChanged("999999"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.bankName)
    }

    @Test
    fun `Should keep only eight digits of the account number`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.AccountNumberChanged("1234567890"))
        advanceUntilIdle()

        assertEquals("12345678", viewModel.uiState.value.accountNumber)
    }

    @Test
    fun `Should check the payee When the details are complete`() = runTest {
        val viewModel = createViewModel(States.validPayee.copy(accountNumber = ""))

        viewModel.onAction(SendMoneyAction.AccountNumberChanged("00000000"))
        advanceUntilIdle()

        assertEquals(PayeeCheckKind.MATCH, viewModel.uiState.value.payeeCheck.kind)
    }

    @Test
    fun `Should not check the payee When the details are incomplete`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.PayeeNameChanged("Mr John Smith"))
        advanceUntilIdle()

        assertEquals(PayeeCheckKind.NONE, viewModel.uiState.value.payeeCheck.kind)
    }

    @Test
    fun `Should clear the payee check When a detail becomes incomplete`() = runTest {
        val viewModel = createViewModel(States.validPayee.copy(payeeCheck = PayeeCheckUi(PayeeCheckKind.MATCH)))

        viewModel.onAction(SendMoneyAction.AccountNumberChanged("0000"))
        advanceUntilIdle()

        assertEquals(PayeeCheckKind.NONE, viewModel.uiState.value.payeeCheck.kind)
    }

    @Test
    fun `Should fill every field When a saved payee is picked`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val payee = viewModel.uiState.value.recentPayees.first().copy(name = "Mum", sortCode = "04-06-68", accountNumber = "00000000")

        viewModel.onAction(SendMoneyAction.RecentPayeeSelected(payee))
        advanceUntilIdle()

        assertEquals(listOf("Mum", "04-06-68", "00000000"), viewModel.uiState.value.let { listOf(it.payeeName, it.sortCode, it.accountNumber) })
    }

    @Test
    fun `Should empty the form When New is tapped`() = runTest {
        val viewModel = createViewModel(States.validPayee)

        viewModel.onAction(SendMoneyAction.NewPayeeClicked)
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.payeeName)
    }

    @Test
    fun `Should highlight the wrong fields When Continue is tapped with bad details`() = runTest {
        val viewModel = createViewModel(States.validPayee.copy(sortCode = "04-06"))

        viewModel.onAction(SendMoneyAction.PayeeContinueClicked)
        advanceUntilIdle()

        assertEquals(listOf(false, true), viewModel.uiState.value.payeeErrors.let { listOf(it.name, it.sortCode) })
    }

    @Test
    fun `Should stay on the payee step When Continue is tapped with bad details`() = runTest {
        val viewModel = createViewModel(States.validPayee.copy(sortCode = "04-06"))

        viewModel.onAction(SendMoneyAction.PayeeContinueClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.PAYEE, viewModel.uiState.value.step)
    }

    @Test
    fun `Should go to the amount step When the details are valid`() = runTest {
        val viewModel = createViewModel(States.validPayee)

        viewModel.onAction(SendMoneyAction.PayeeContinueClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AMOUNT, viewModel.uiState.value.step)
    }

    @Test
    fun `Should clear a field's error When it is edited`() = runTest {
        val viewModel = createViewModel(States.validPayee.copy(sortCode = "04-06"))
        viewModel.onAction(SendMoneyAction.PayeeContinueClicked)
        viewModel.onAction(SendMoneyAction.SortCodeChanged("040668"))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.payeeErrors.sortCode)
    }

    @Test
    fun `Should remember the save payee choice`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SendMoneyAction.SaveAsPayeeChanged(false))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.saveAsPayee)
    }

    // --- Step 2: amount ----------------------------------------------------------

    @Test
    fun `Should be OK When the amount is within the balance`() = runTest {
        val viewModel = createViewModel(States.amount.copy(amountInput = ""))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountChanged("20"))
        advanceUntilIdle()

        assertEquals(AmountKind.OK, viewModel.uiState.value.amountCheck.kind)
    }

    @Test
    fun `Should warn When the amount dips into the overdraft`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountChanged("80"))
        advanceUntilIdle()

        assertEquals(AmountKind.OVERDRAFT, viewModel.uiState.value.amountCheck.kind)
    }

    @Test
    fun `Should block When the amount is over the limit`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountChanged("200"))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.amountCheck.canContinue)
    }

    @Test
    fun `Should type the amount When a quick amount is tapped`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.QuickAmountClicked("50"))
        advanceUntilIdle()

        assertEquals("50", viewModel.uiState.value.amountInput)
    }

    @Test
    fun `Should clean up what is typed`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountChanged("£1a2.345"))
        advanceUntilIdle()

        assertEquals("12.34", viewModel.uiState.value.amountInput)
    }

    @Test
    fun `Should go to confirm When Continue is tapped with a valid amount`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountContinueClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.CONFIRM, viewModel.uiState.value.step)
    }

    @Test
    fun `Should build the confirmation summary`() = runTest {
        val viewModel = createViewModel(States.amount)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountContinueClicked)
        advanceUntilIdle()

        assertEquals("Approve in Monzo", viewModel.uiState.value.confirmation.approveLabel)
    }

    @Test
    fun `Should stay on the amount step When over the limit`() = runTest {
        val viewModel = createViewModel(States.amount.copy(amountInput = "200"))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountContinueClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AMOUNT, viewModel.uiState.value.step)
    }

    @Test
    fun `Should go back one step at a time`() = runTest {
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.BackClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AMOUNT, viewModel.uiState.value.step)
    }

    @Test
    fun `Should not go back While authorising`() = runTest {
        val viewModel = createViewModel(States.authorising)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.BackClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AUTHORISING, viewModel.uiState.value.step)
    }

    // --- Step 3: approve -----------------------------------------------------------

    @Test
    fun `Should create the payment with a new idempotency key`() = runTest {
        val key = slot<String>()
        coEvery { submitPayment(any(), capture(key)) } returns Result.Success(created)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals("key-1", key.captured)
    }

    @Test
    fun `Should send the confirmed details`() = runTest {
        val command = slot<SubmitPaymentCommand>()
        coEvery { submitPayment(capture(command), any()) } returns Result.Success(created)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(
            SubmitPaymentCommand(BigDecimal("20"), "Mr John Smith", "04-06-68", "00000000", "Rent June"),
            command.captured,
        )
    }

    @Test
    fun `Should move to authorising with the payment id When the payment is created`() = runTest {
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AUTHORISING to "pay_1", viewModel.uiState.value.let { it.step to it.paymentId })
    }

    @Test
    fun `Should open the SDK with the id and resource token`() = runTest {
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ApproveClicked)
            assertEquals(SendMoneyEffect.LaunchAuthorisation("pay_1", "tok"), awaitItem())
        }
    }

    @Test
    fun `Should not open the SDK When the payment approves itself`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Success(created.copy(requiresExternalAuthorisation = false))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ApproveClicked)
            advanceUntilIdle()
            expectNoEvents()
        }
    }

    @Test
    fun `Should save the payee When the toggle is on`() = runTest {
        val viewModel = createViewModel(States.confirm.copy(saveAsPayee = true))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        coVerify { savedPayeeRepository.savePayee(Payee("Mr John Smith", "04-06-68", "00000000")) }
    }

    @Test
    fun `Should not save the payee When the toggle is off`() = runTest {
        val viewModel = createViewModel(States.confirm.copy(saveAsPayee = false))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        coVerify(exactly = 0) { savedPayeeRepository.savePayee(any()) }
    }

    @Test
    fun `Should tell the simulator which outcome was chosen`() = runTest {
        val fake = FakePaymentSimulator(isAvailable = true)
        val viewModel = createViewModel(States.confirm.copy(selectedSimulation = SimulatedOutcome.CANCELED), simulator = fake)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(SimulatedOutcome.CANCELED, fake.last)
    }

    @Test
    fun `Should offer the failure chips only When the simulator is available`() = runTest {
        val viewModel = createViewModel(simulator = FakePaymentSimulator(isAvailable = true))

        advanceUntilIdle()

        assertEquals(SimulatedOutcome.entries, viewModel.uiState.value.simulationOptions)
    }

    @Test
    fun `Should hide the failure chips When the real API is used`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.simulationOptions.isEmpty())
    }

    @Test
    fun `Should select and deselect a simulated outcome`() = runTest {
        val fake = FakePaymentSimulator(isAvailable = true)
        val viewModel = createViewModel(simulator = fake)

        viewModel.onAction(SendMoneyAction.SimulationSelected(SimulatedOutcome.PROVIDER_REJECTED))
        advanceUntilIdle()

        assertEquals(SimulatedOutcome.PROVIDER_REJECTED, viewModel.uiState.value.selectedSimulation)
    }

    // --- Idempotency ---------------------------------------------------------------

    @Test
    fun `Should keep the key and stay on confirm When the network fails`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.CONFIRM to "key-1", viewModel.uiState.value.let { it.step to it.idempotencyKey })
    }

    @Test
    fun `Should reuse the same idempotency key When retrying after a network failure`() = runTest {
        val keys = mutableListOf<String>()
        coEvery { submitPayment(any(), capture(keys)) } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(listOf("key-1", "key-1"), keys)
    }

    @Test
    fun `Should only generate one key for both attempts`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(1, keyProvider.generated)
    }

    @Test
    fun `Should be able to approve again When the network failure is shown`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.REQUEST_TIMEOUT)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `Should show a message When creating the payment fails`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ApproveClicked)
            assertTrue(awaitItem() is SendMoneyEffect.ShowMessage)
        }
    }

    private fun TestScope.approveWithTooLittleInTheWallet(): SendMoneyViewModel {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.INSUFFICIENT_FUNDS)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `Should show the not enough money screen When the wallet cannot cover the payment`() = runTest {
        val viewModel = approveWithTooLittleInTheWallet()

        assertEquals(
            listOf(SendMoneyStep.FAILURE, "INSUFFICIENT_FUNDS", "insufficient_funds"),
            viewModel.uiState.value.let { listOf(it.step, it.failure.title, it.failure.reason) },
        )
    }

    @Test
    fun `Should reload the balance When the wallet cannot cover the payment`() = runTest {
        approveWithTooLittleInTheWallet()

        coVerify(exactly = 2) { getPayableAccounts() }
    }

    @Test
    fun `Should say it is taking longer When polling runs out of time`() = runTest {
        every { observePaymentStatus("pay_1") } returns flowOf(Result.Error(DataError.NetworkError.REQUEST_TIMEOUT))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.progress.isSlow)
    }

    @Test
    fun `Should not say it is taking longer When the connection drops`() = runTest {
        every { observePaymentStatus("pay_1") } returns flowOf(Result.Error(DataError.NetworkError.NO_INTERNET))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.progress.isSlow)
    }

    @Test
    fun `Should route to Connect Bank When creating the payment is unauthorised`() = runTest {
        coEvery { submitPayment(any(), any()) } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ApproveClicked)
            assertEquals(SendMoneyEffect.NavigateToConnectBank, awaitItem())
        }
    }

    @Test
    fun `Should drop the key When the amount is edited`() = runTest {
        val viewModel = createViewModel(States.amount.copy(idempotencyKey = "key-1"))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AmountChanged("30"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.idempotencyKey)
    }

    @Test
    fun `Should drop the key When the sort code is edited`() = runTest {
        val viewModel = createViewModel(States.confirm.copy(idempotencyKey = "key-1"))

        viewModel.onAction(SendMoneyAction.SortCodeChanged("999999"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.idempotencyKey)
    }

    @Test
    fun `Should keep the key When the amount is re-checked without a change`() = runTest {
        val viewModel = createViewModel(States.confirm.copy(idempotencyKey = "key-1"))

        advanceUntilIdle()

        assertEquals("key-1", viewModel.uiState.value.idempotencyKey)
    }

    // --- Step 4/5/6: polling -------------------------------------------------------

    private fun statuses(vararg updates: PaymentStatusUpdate): Flow<Result<PaymentStatusUpdate, DataError>> =
        flowOf(*updates.map { Result.Success(it) }.toTypedArray())

    private fun update(status: PaymentStatus, reason: String? = null, stage: String? = null) =
        PaymentStatusUpdate("pay_1", status, stage, reason)

    @Test
    fun `Should follow the status through the timeline`() = runTest {
        val flow = MutableSharedFlow<Result<PaymentStatusUpdate, DataError>>()
        every { observePaymentStatus("pay_1") } returns flow
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        flow.emit(Result.Success(update(PaymentStatus.AUTHORIZED)))
        advanceUntilIdle()

        assertEquals("authorized" to "AUTHORIZED", viewModel.uiState.value.let { it.paymentStatus to it.progress.title })
    }

    @Test
    fun `Should show success with the re-fetched balance When the payment executes`() = runTest {
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.AUTHORIZED), update(PaymentStatus.EXECUTED))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(SendMoneyStep.SUCCESS, "20", "24.01", "pay_1"),
            viewModel.uiState.value.let { listOf(it.step, it.success.title, it.success.newBalanceText, it.success.paymentId) },
        )
    }

    @Test
    fun `Should show success When the payment settles`() = runTest {
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.SETTLED))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    @Test
    fun `Should still show success When the balance cannot be re-fetched`() = runTest {
        coEvery { getPayableAccounts() } returnsMany listOf(
            Result.Success(listOf(accountWithBalance("acc-1"))),
            Result.Error(DataError.NetworkError.NO_INTERNET),
        )
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.EXECUTED))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.success.newBalanceText)
    }


    private fun failWith(reason: String, stage: String) {
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.FAILED, reason, stage))
    }

    @Test
    fun `Should show not enough money When the payment fails with insufficient_funds`() = runTest {
        failWith("insufficient_funds", "authorization_required")
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(listOf(SendMoneyStep.FAILURE, "INSUFFICIENT_FUNDS", "authorization_required", "insufficient_funds"),
            viewModel.uiState.value.let { listOf(it.step, it.failure.title, it.failure.stage, it.failure.reason) })
    }

    @Test
    fun `Should show cancelled When the payment fails with canceled`() = runTest {
        failWith("canceled", "authorizing")
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals("CANCELED", viewModel.uiState.value.failure.title)
    }

    @Test
    fun `Should show invalid details When the payment fails with invalid_account_details`() = runTest {
        failWith("invalid_account_details", "authorization_required")
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals("INVALID_DETAILS", viewModel.uiState.value.failure.title)
    }

    @Test
    fun `Should show bank declined When the payment fails with provider_rejected`() = runTest {
        failWith("provider_rejected", "authorized")
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals("BANK_DECLINED", viewModel.uiState.value.failure.title)
    }

    @Test
    fun `Should forget the idempotency key When the payment fails`() = runTest {
        failWith("canceled", "authorizing")
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.idempotencyKey)
    }

    @Test
    fun `Should go back to the amount When Change amount is tapped`() = runTest {
        val viewModel = createViewModel(
            States.authorising.copy(
                step = SendMoneyStep.FAILURE,
                failure = PaymentFailureUi(primaryTarget = SendMoneyStep.AMOUNT),
            ),
        )
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.FailurePrimaryClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AMOUNT, viewModel.uiState.value.step)
    }

    @Test
    fun `Should forget the failed payment When trying again`() = runTest {
        val viewModel = createViewModel(
            States.authorising.copy(step = SendMoneyStep.FAILURE, failure = PaymentFailureUi(primaryTarget = SendMoneyStep.CONFIRM)),
        )
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.FailurePrimaryClicked)
        advanceUntilIdle()

        assertEquals(listOf(null, null), viewModel.uiState.value.let { listOf(it.paymentId, it.idempotencyKey) })
    }

    @Test
    fun `Should open support from a bank decline`() = runTest {
        val viewModel = createViewModel(
            States.authorising.copy(step = SendMoneyStep.FAILURE, failure = PaymentFailureUi(secondaryIsSupport = true)),
        )
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.FailureSecondaryClicked)
            assertEquals(SendMoneyEffect.OpenSupport("pay_1"), awaitItem())
        }
    }

    @Test
    fun `Should close the sheet from the other failures`() = runTest {
        val viewModel = createViewModel(States.authorising.copy(step = SendMoneyStep.FAILURE, failure = PaymentFailureUi()))
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.FailureSecondaryClicked)
            assertEquals(SendMoneyEffect.Close, awaitItem())
        }
    }

    @Test
    fun `Should show cancelled When the user backs out of the SDK`() = runTest {
        val viewModel = createViewModel(States.authorising)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.CANCELLED))
        advanceUntilIdle()

        assertEquals(listOf(SendMoneyStep.FAILURE, "CANCELED"), viewModel.uiState.value.let { listOf(it.step, it.failure.title) })
    }

    @Test
    fun `Should keep waiting When the SDK reports the payment was approved`() = runTest {
        val viewModel = createViewModel(States.authorising)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.COMPLETED))
        advanceUntilIdle()

        assertEquals(SendMoneyStep.AUTHORISING, viewModel.uiState.value.step)
    }

    @Test
    fun `Should show a message When the SDK cannot run`() = runTest {
        val viewModel = createViewModel(States.authorising)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.FAILED))
            assertTrue(awaitItem() is SendMoneyEffect.ShowMessage)
        }
    }

    @Test
    fun `Should offer Check again When polling gives up`() = runTest {
        every { observePaymentStatus("pay_1") } returns flowOf(Result.Error(DataError.NetworkError.NO_INTERNET))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.progress.isStalled)
    }

    @Test
    fun `Should poll again When Check again is tapped`() = runTest {
        val viewModel = createViewModel(States.authorising.copy(progress = PaymentProgressUi(isStalled = true)))
        advanceUntilIdle()
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.SETTLED))

        viewModel.onAction(SendMoneyAction.CheckAgainClicked)
        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    // Polls fail while the app is behind the bank's page, so the SDK closing must restart them.
    @Test
    fun `Should poll again When the SDK closes after polling gave up in the background`() = runTest {
        every { observePaymentStatus("pay_1") } returns flowOf(Result.Error(DataError.NetworkError.NO_INTERNET))
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.EXECUTED))

        viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.COMPLETED))
        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    @Test
    fun `Should poll again When the SDK fails after polling gave up`() = runTest {
        val viewModel = createViewModel(States.authorising.copy(progress = PaymentProgressUi(isStalled = true)))
        advanceUntilIdle()
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.EXECUTED))

        viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.FAILED))
        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    @Test
    fun `Should ignore a late status for a cancelled payment`() = runTest {
        val flow = MutableSharedFlow<Result<PaymentStatusUpdate, DataError>>()
        every { observePaymentStatus("pay_1") } returns flow
        val viewModel = createViewModel(States.confirm)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()
        viewModel.onAction(SendMoneyAction.AuthorisationFinished(AuthorisationOutcome.CANCELLED))
        advanceUntilIdle()

        flow.emit(Result.Success(update(PaymentStatus.EXECUTED)))
        advanceUntilIdle()

        assertEquals(SendMoneyStep.FAILURE, viewModel.uiState.value.step)
    }

    // --- Success actions -----------------------------------------------------------

    @Test
    fun `Should empty the form When Send Another is tapped`() = runTest {
        val viewModel = createViewModel(States.amount.copy(step = SendMoneyStep.SUCCESS, paymentId = "pay_1"))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.SendAnotherClicked)
        advanceUntilIdle()

        assertEquals(listOf(SendMoneyStep.PAYEE, "", null), viewModel.uiState.value.let { listOf(it.step, it.payeeName, it.paymentId) })
    }

    @Test
    fun `Should open transactions and close the sheet When View Transaction is tapped`() = runTest {
        val viewModel = createViewModel(States.amount.copy(step = SendMoneyStep.SUCCESS))
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ViewTransactionClicked)
            assertEquals(listOf(SendMoneyEffect.NavigateToTransactions, SendMoneyEffect.Close), listOf(awaitItem(), awaitItem()))
        }
    }

    @Test
    fun `Should go home and close the sheet When Back to Home is tapped`() = runTest {
        val viewModel = createViewModel(States.amount.copy(step = SendMoneyStep.SUCCESS))
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.BackToHomeClicked)
            assertEquals(listOf(SendMoneyEffect.NavigateToHome, SendMoneyEffect.Close), listOf(awaitItem(), awaitItem()))
        }
    }

    @Test
    fun `Should close the sheet When the close button is tapped`() = runTest {
        val viewModel = createViewModel()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.CloseClicked)
            assertEquals(SendMoneyEffect.Close, awaitItem())
        }
    }

    // --- Restoration -----------------------------------------------------------------

    private fun restoredFrom(state: SendMoneyUiState) = createViewModel(
        initialState = SendMoneyUiState(),
        savedStateHandle = SavedStateHandle(mapOf("ui_state" to state)),
    )

    @Test
    fun `Should come back on the same step When restored mid-flow`() = runTest {
        val viewModel = restoredFrom(States.amount)

        advanceUntilIdle()

        assertEquals(SendMoneyStep.AMOUNT to "20", viewModel.uiState.value.let { it.step to it.amountInput })
    }

    @Test
    fun `Should keep the payment id and key When restored while authorising`() = runTest {
        val viewModel = restoredFrom(States.authorising)

        advanceUntilIdle()

        assertEquals("pay_1" to "key-1", viewModel.uiState.value.let { it.paymentId to it.idempotencyKey })
    }

    @Test
    fun `Should resume polling When restored while authorising`() = runTest {
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.SETTLED))
        val viewModel = restoredFrom(States.authorising)

        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    @Test
    fun `Should not create a second payment When restored while authorising`() = runTest {
        restoredFrom(States.authorising)

        advanceUntilIdle()

        coVerify(exactly = 0) { submitPayment(any(), any()) }
    }

    @Test
    fun `Should allow approving again with the same key When restored mid-submit`() = runTest {
        val keys = mutableListOf<String>()
        coEvery { submitPayment(any(), capture(keys)) } returns Result.Success(created)
        val viewModel = restoredFrom(States.confirm.copy(isSubmitting = true, idempotencyKey = "key-9"))
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        assertEquals(listOf("key-9"), keys)
    }

    @Test
    fun `Should still show success When the accounts cannot be reloaded after restore`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        every { observePaymentStatus("pay_1") } returns statuses(update(PaymentStatus.EXECUTED))
        val viewModel = restoredFrom(States.authorising)

        advanceUntilIdle()

        assertEquals(SendMoneyStep.SUCCESS, viewModel.uiState.value.step)
    }

    @Test
    fun `Should not show the loading skeleton over restored accounts`() = runTest {
        val viewModel = restoredFrom(States.amount.copy(loadStatus = SendMoneyLoadStatus.CONTENT))

        assertEquals(SendMoneyLoadStatus.CONTENT, viewModel.uiState.value.loadStatus)
    }

    @Test
    fun `Should say why When Approve cannot reload the account after restore`() = runTest {
        coEvery { getPayableAccounts() } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = restoredFrom(States.confirm)
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onAction(SendMoneyAction.ApproveClicked)
            advanceUntilIdle()

            assertEquals(
                SendMoneyEffect.ShowMessage(DataError.NetworkError.NO_INTERNET.asUiText()),
                expectMostRecentItem(),
            )
        }
    }

    @Test
    fun `Should submit When the account loads again on Approve after restore`() = runTest {
        coEvery { getPayableAccounts() } returnsMany listOf(
            Result.Error(DataError.NetworkError.NO_INTERNET),
            Result.Success(listOf(accountWithBalance("acc-1"))),
        )
        val viewModel = restoredFrom(States.confirm)
        advanceUntilIdle()

        viewModel.onAction(SendMoneyAction.ApproveClicked)
        advanceUntilIdle()

        coVerify(exactly = 1) { submitPayment(any(), any()) }
    }
}
