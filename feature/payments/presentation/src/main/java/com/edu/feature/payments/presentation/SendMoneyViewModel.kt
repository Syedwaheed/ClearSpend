package com.edu.feature.payments.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.domain.util.onError
import com.edu.core.domain.util.onSuccess
import com.edu.core.presentation.ui.UiText
import com.edu.core.presentation.ui.asUiText
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.core.presentation.ui.state.MviViewModel
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.domain.repository.PaymentSimulator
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
import com.edu.feature.payments.domain.usecase.PayeeFieldLimits
import com.edu.feature.payments.domain.usecase.SanitiseAmountInputUseCase
import com.edu.feature.payments.domain.usecase.SubmitPaymentCommand
import com.edu.feature.payments.domain.usecase.SubmitPaymentUseCase
import com.edu.feature.payments.domain.usecase.ValidateAmountUseCase
import com.edu.feature.payments.domain.usecase.ValidatePayeeDetailsUseCase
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
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeErrorsUi
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.PaymentSuccessUi
import com.edu.feature.payments.presentation.model.SendMoneyLoadStatus
import com.edu.feature.payments.presentation.model.SendMoneyStep
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Drives all six Send Money steps (screens 24-38). Every intent, including the
 * results of polling `GET /v3/payments/{id}` and of the TrueLayer SDK, goes
 * through the sequential action queue, so state is only ever written in the
 * order things happened. The polling coroutine itself never touches state; it
 * only enqueues [SendMoneyAction.StatusReceived].
 */
class SendMoneyViewModel(
    savedStateHandle: SavedStateHandle,
    initialState: SendMoneyUiState,
    private val getPayableAccounts: GetPayableAccountsUseCase,
    private val getRecentPayees: GetRecentPayeesUseCase,
    private val savedPayeeRepository: SavedPayeeRepository,
    private val sanitiseAmountInput: SanitiseAmountInputUseCase,
    private val validateAmount: ValidateAmountUseCase,
    private val normaliseSortCode: NormaliseSortCodeUseCase,
    private val normaliseAccountNumber: NormaliseAccountNumberUseCase,
    private val validatePayeeDetails: ValidatePayeeDetailsUseCase,
    private val getBankForSortCode: GetBankForSortCodeUseCase,
    private val checkPayee: CheckPayeeUseCase,
    private val getIdempotencyKey: GetIdempotencyKeyUseCase,
    private val submitPayment: SubmitPaymentUseCase,
    private val observePaymentStatus: ObservePaymentStatusUseCase,
    private val mapFailureReason: MapFailureReasonUseCase,
    private val paymentSimulator: PaymentSimulator,
    private val fromAccountMapper: FromAccountUiMapper,
    private val payeeMapper: PayeeUiMapper,
    private val payeeCheckMapper: PayeeCheckUiMapper,
    private val amountCheckMapper: AmountCheckUiMapper,
    private val confirmationMapper: ConfirmationUiMapper,
    private val progressMapper: PaymentProgressUiMapper,
    private val successMapper: PaymentSuccessUiMapper,
    private val failureMapper: PaymentFailureUiMapper,
) : MviViewModel<SendMoneyUiState, SendMoneyPartialState, SendMoneyAction>(
    savedStateHandle = savedStateHandle,
    initialState = initialState,
) {

    private val _effect = Channel<SendMoneyEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    /**
     * Domain accounts + balances behind the UI models, needed to check amounts.
     * Reloaded on every start (including after process death), never restored.
     */
    private var accounts: List<AccountWithBalance> = emptyList()
    private var pollJob: Job? = null

    init {
        onAction(SendMoneyAction.LoadData)
        if (isStateRestored) onAction(SendMoneyAction.Restored)
    }

    override fun onCleared() {
        pollJob?.cancel()
        super.onCleared()
    }

    override fun handleAction(action: SendMoneyAction): Flow<SendMoneyPartialState> = when (action) {
        SendMoneyAction.LoadData, SendMoneyAction.RetryClicked -> load()
        SendMoneyAction.Restored -> restored()
        SendMoneyAction.CloseClicked -> sendEffect(SendMoneyEffect.Close)
        SendMoneyAction.BackClicked -> back()

        SendMoneyAction.AccountPickerToggled -> flowOfPartial(SendMoneyPartialState.AccountPickerToggled)
        is SendMoneyAction.AccountSelected -> selectAccount(action.accountId)
        is SendMoneyAction.RecentPayeeSelected -> pickPayee(action)
        SendMoneyAction.NewPayeeClicked -> flowOfPartial(SendMoneyPartialState.PayeeCleared)
        is SendMoneyAction.PayeeNameChanged -> payeeFieldChanged(
            SendMoneyPartialState.PayeeNameChanged(action.value.take(PayeeFieldLimits.NAME_MAX)),
        )
        is SendMoneyAction.SortCodeChanged -> flow {
            val sortCode = normaliseSortCode(action.value)
            emit(SendMoneyPartialState.SortCodeChanged(sortCode, getBankForSortCode(sortCode)))
            emitPayeeCheck()
        }
        is SendMoneyAction.AccountNumberChanged -> payeeFieldChanged(
            SendMoneyPartialState.AccountNumberChanged(normaliseAccountNumber(action.value)),
        )
        is SendMoneyAction.ReferenceChanged -> payeeFieldChanged(
            SendMoneyPartialState.ReferenceChanged(action.value.take(PayeeFieldLimits.REFERENCE_MAX)),
        )
        is SendMoneyAction.SaveAsPayeeChanged -> flowOfPartial(SendMoneyPartialState.SaveAsPayeeChanged(action.save))
        SendMoneyAction.PayeeContinueClicked -> continueFromPayee()

        is SendMoneyAction.AmountChanged -> changeAmount(action.value)
        is SendMoneyAction.QuickAmountClicked -> changeAmount(action.value)
        SendMoneyAction.AmountContinueClicked -> continueFromAmount()

        is SendMoneyAction.SimulationSelected -> flow {
            paymentSimulator.simulate(action.outcome)
            emit(SendMoneyPartialState.SimulationChanged(action.outcome))
        }
        SendMoneyAction.ApproveClicked -> approve()

        is SendMoneyAction.AuthorisationFinished -> authorisationFinished(action.outcome)
        SendMoneyAction.CheckAgainClicked -> flow { resumePolling() }
        is SendMoneyAction.StatusReceived -> statusReceived(action.result)

        SendMoneyAction.ViewTransactionClicked -> sendEffects(SendMoneyEffect.NavigateToTransactions, SendMoneyEffect.Close)
        SendMoneyAction.BackToHomeClicked -> sendEffects(SendMoneyEffect.NavigateToHome, SendMoneyEffect.Close)
        SendMoneyAction.SendAnotherClicked -> flow {
            emit(SendMoneyPartialState.FormReset)
            emitAll(load())
        }
        SendMoneyAction.FailurePrimaryClicked -> flow {
            emit(SendMoneyPartialState.AttemptAbandoned(uiState.value.failure.primaryTarget))
        }
        SendMoneyAction.FailureSecondaryClicked -> flow {
            val state = uiState.value
            _effect.send(if (state.failure.secondaryIsSupport) SendMoneyEffect.OpenSupport(state.paymentId) else SendMoneyEffect.Close)
        }
    }

    override fun reduceUiState(
        previousState: SendMoneyUiState,
        partialState: SendMoneyPartialState,
    ): SendMoneyUiState = when (partialState) {
        is SendMoneyPartialState.LoadStatusChanged -> previousState.copy(loadStatus = partialState.status)
        is SendMoneyPartialState.AccountsLoaded -> previousState.copy(accounts = partialState.accounts)
        is SendMoneyPartialState.RecentPayeesLoaded -> previousState.copy(recentPayees = partialState.payees)
        is SendMoneyPartialState.SimulationOptionsLoaded -> previousState.copy(simulationOptions = partialState.options)
        is SendMoneyPartialState.SimulationChanged -> previousState.copy(selectedSimulation = partialState.outcome)

        SendMoneyPartialState.AccountPickerToggled -> previousState.copy(isAccountPickerOpen = !previousState.isAccountPickerOpen)
        is SendMoneyPartialState.AccountSelected ->
            previousState.copy(selectedAccountId = partialState.accountId, isAccountPickerOpen = false)
        is SendMoneyPartialState.PayeePicked -> previousState.copy(
            payeeName = partialState.name,
            sortCode = partialState.sortCode,
            accountNumber = partialState.accountNumber,
            bankName = partialState.bankName,
            payeeCheck = PayeeCheckUi(),
            payeeErrors = PayeeErrorsUi(),
            idempotencyKey = null,
        )
        SendMoneyPartialState.PayeeCleared -> previousState.copy(
            payeeName = "",
            sortCode = "",
            accountNumber = "",
            reference = "",
            bankName = null,
            payeeCheck = PayeeCheckUi(),
            payeeErrors = PayeeErrorsUi(),
            idempotencyKey = null,
        )
        // A different payment needs a different Idempotency-Key, so any real edit drops the key.
        is SendMoneyPartialState.PayeeNameChanged -> previousState.copy(
            payeeName = partialState.value,
            payeeErrors = previousState.payeeErrors.copy(name = false),
            idempotencyKey = previousState.idempotencyKey.unlessChanged(previousState.payeeName, partialState.value),
        )
        is SendMoneyPartialState.SortCodeChanged -> previousState.copy(
            sortCode = partialState.value,
            bankName = partialState.bankName,
            payeeErrors = previousState.payeeErrors.copy(sortCode = false),
            idempotencyKey = previousState.idempotencyKey.unlessChanged(previousState.sortCode, partialState.value),
        )
        is SendMoneyPartialState.AccountNumberChanged -> previousState.copy(
            accountNumber = partialState.value,
            payeeErrors = previousState.payeeErrors.copy(accountNumber = false),
            idempotencyKey = previousState.idempotencyKey.unlessChanged(previousState.accountNumber, partialState.value),
        )
        is SendMoneyPartialState.ReferenceChanged -> previousState.copy(
            reference = partialState.value,
            payeeErrors = previousState.payeeErrors.copy(reference = false),
            idempotencyKey = previousState.idempotencyKey.unlessChanged(previousState.reference, partialState.value),
        )
        is SendMoneyPartialState.SaveAsPayeeChanged -> previousState.copy(saveAsPayee = partialState.save)
        is SendMoneyPartialState.PayeeChecked -> previousState.copy(payeeCheck = partialState.check)
        is SendMoneyPartialState.PayeeErrorsShown -> previousState.copy(payeeErrors = partialState.errors)

        is SendMoneyPartialState.AmountUpdated -> previousState.copy(
            amountInput = partialState.input,
            amountCheck = partialState.check,
            idempotencyKey = previousState.idempotencyKey.unlessChanged(previousState.amountInput, partialState.input),
        )
        is SendMoneyPartialState.StepChanged -> previousState.copy(step = partialState.step)
        is SendMoneyPartialState.ConfirmationReady ->
            previousState.copy(step = SendMoneyStep.CONFIRM, confirmation = partialState.confirmation)

        is SendMoneyPartialState.IdempotencyKeyAssigned -> previousState.copy(idempotencyKey = partialState.key)
        is SendMoneyPartialState.SubmittingChanged -> previousState.copy(isSubmitting = partialState.isSubmitting)
        is SendMoneyPartialState.PaymentCreated -> previousState.copy(
            step = SendMoneyStep.AUTHORISING,
            isSubmitting = false,
            paymentId = partialState.paymentId,
            paymentStatus = partialState.status,
            progress = partialState.progress,
        )
        is SendMoneyPartialState.ProgressUpdated ->
            previousState.copy(paymentStatus = partialState.status, progress = partialState.progress)
        is SendMoneyPartialState.PollingStalled ->
            previousState.copy(progress = previousState.progress.copy(isStalled = true, isSlow = partialState.timedOut))
        SendMoneyPartialState.PollingResumed -> previousState.copy(progress = previousState.progress.copy(isStalled = false, isSlow = false))
        is SendMoneyPartialState.PaymentSucceeded -> previousState.copy(
            step = SendMoneyStep.SUCCESS,
            paymentStatus = partialState.status,
            success = partialState.success,
            idempotencyKey = null,
        )
        is SendMoneyPartialState.PaymentFailed -> previousState.copy(
            step = SendMoneyStep.FAILURE,
            isSubmitting = false,
            failure = partialState.failure,
            idempotencyKey = null,
        )
        is SendMoneyPartialState.AttemptAbandoned -> previousState.copy(
            step = partialState.step,
            isSubmitting = false,
            paymentId = null,
            idempotencyKey = null,
            paymentStatus = null,
            progress = PaymentProgressUi(),
            success = PaymentSuccessUi(),
            failure = PaymentFailureUi(),
        )
        SendMoneyPartialState.FormReset -> SendMoneyUiState(
            loadStatus = previousState.loadStatus,
            accounts = previousState.accounts,
            selectedAccountId = previousState.selectedAccountId,
            recentPayees = previousState.recentPayees,
            simulationOptions = previousState.simulationOptions,
            selectedSimulation = previousState.selectedSimulation,
        )
    }

    // --- Loading ---------------------------------------------------------------

    private fun load(): Flow<SendMoneyPartialState> = flow {
        emit(
            SendMoneyPartialState.SimulationOptionsLoaded(
                if (paymentSimulator.isAvailable) SimulatedOutcome.entries else emptyList(),
            ),
        )
        // Content restored after process death stays on screen while it reloads.
        if (uiState.value.accounts.isEmpty()) emit(SendMoneyPartialState.LoadStatusChanged(SendMoneyLoadStatus.LOADING))
        getPayableAccounts()
            .onSuccess { loaded ->
                accounts = loaded
                if (loaded.isEmpty()) {
                    emit(SendMoneyPartialState.LoadStatusChanged(SendMoneyLoadStatus.EMPTY))
                } else {
                    emit(SendMoneyPartialState.AccountsLoaded(fromAccountMapper.mapList(loaded)))
                    val selectedId = uiState.value.selectedAccountId
                        ?.takeIf { id -> loaded.any { it.account.accountId == id } }
                        ?: loaded.first().account.accountId
                    emit(SendMoneyPartialState.AccountSelected(selectedId))
                    emit(SendMoneyPartialState.LoadStatusChanged(SendMoneyLoadStatus.CONTENT))
                    emitRecentPayees(selectedId)
                    emitAmountCheck()
                }
            }
            .onError { error ->
                if (error == DataError.NetworkError.UNAUTHORIZED) _effect.send(SendMoneyEffect.NavigateToConnectBank)
                if (uiState.value.accounts.isEmpty()) emit(SendMoneyPartialState.LoadStatusChanged(SendMoneyLoadStatus.ERROR))
            }
    }

    private fun restored(): Flow<SendMoneyPartialState> = flow {
        // A create that was in flight when the process died is retried with the same key.
        emit(SendMoneyPartialState.SubmittingChanged(false))
        val state = uiState.value
        val paymentId = state.paymentId
        if (state.step == SendMoneyStep.AUTHORISING && paymentId != null) {
            emit(SendMoneyPartialState.PollingResumed)
            startPolling(paymentId)
        }
    }

    private suspend fun FlowCollector<SendMoneyPartialState>.emitRecentPayees(accountId: String) {
        emit(SendMoneyPartialState.RecentPayeesLoaded(payeeMapper.mapList(getRecentPayees(accountId))))
    }

    // --- Step 1: payee ---------------------------------------------------------

    private fun selectAccount(accountId: String): Flow<SendMoneyPartialState> = flow {
        emit(SendMoneyPartialState.AccountSelected(accountId))
        emitRecentPayees(accountId)
        emitAmountCheck()
    }

    private fun pickPayee(action: SendMoneyAction.RecentPayeeSelected): Flow<SendMoneyPartialState> = flow {
        val payee = action.payee
        val sortCode = payee.sortCode.orEmpty()
        emit(SendMoneyPartialState.PayeePicked(payee.name, sortCode, payee.accountNumber.orEmpty(), getBankForSortCode(sortCode)))
        emitPayeeCheck()
    }

    private fun payeeFieldChanged(partial: SendMoneyPartialState): Flow<SendMoneyPartialState> = flow {
        emit(partial)
        emitPayeeCheck()
    }

    /** Confirmation of Payee once name, sort code and account number are valid; otherwise clears the card. */
    private suspend fun FlowCollector<SendMoneyPartialState>.emitPayeeCheck() {
        val state = uiState.value
        val validation = validatePayeeDetails(state.payeeName, state.sortCode, state.accountNumber, state.reference)
        if (validation.canCheckPayee) {
            val check = checkPayee(state.payeeName, state.sortCode, state.accountNumber)
            emit(SendMoneyPartialState.PayeeChecked(payeeCheckMapper.map(PayeeCheckInput(check, state.bankName))))
        } else if (state.payeeCheck.kind != PayeeCheckKind.NONE) {
            emit(SendMoneyPartialState.PayeeChecked(PayeeCheckUi()))
        }
    }

    private fun continueFromPayee(): Flow<SendMoneyPartialState> = flow {
        val state = uiState.value
        val validation = validatePayeeDetails(state.payeeName, state.sortCode, state.accountNumber, state.reference)
        if (!validation.isValid) {
            emit(
                SendMoneyPartialState.PayeeErrorsShown(
                    PayeeErrorsUi(
                        name = !validation.nameValid,
                        sortCode = !validation.sortCodeValid,
                        accountNumber = !validation.accountNumberValid,
                        reference = !validation.referenceValid,
                    ),
                ),
            )
            return@flow
        }
        emit(SendMoneyPartialState.PayeeErrorsShown(PayeeErrorsUi()))
        emit(SendMoneyPartialState.StepChanged(SendMoneyStep.AMOUNT))
        emitAmountCheck()
    }

    // --- Step 2: amount --------------------------------------------------------

    private fun changeAmount(raw: String): Flow<SendMoneyPartialState> = flow {
        val input = sanitiseAmountInput(raw)
        emit(SendMoneyPartialState.AmountUpdated(input, amountCheckFor(input)))
    }

    private suspend fun FlowCollector<SendMoneyPartialState>.emitAmountCheck() {
        val input = uiState.value.amountInput
        if (input.isNotEmpty()) emit(SendMoneyPartialState.AmountUpdated(input, amountCheckFor(input)))
    }

    private fun amountCheckFor(input: String): AmountCheckUi {
        val balance = selectedAccount()?.balance ?: return AmountCheckUi()
        return amountCheckMapper.map(validateAmount(input, balance.available, balance.overdraft))
    }

    private fun selectedAccount(): AccountWithBalance? {
        val id = uiState.value.selectedAccountId
        return accounts.firstOrNull { it.account.accountId == id } ?: accounts.firstOrNull()
    }

    private fun continueFromAmount(): Flow<SendMoneyPartialState> = flow {
        balanceForSubmit() ?: return@flow
        val state = uiState.value
        val account = selectedAccount() ?: return@flow
        val balance = account.balance ?: return@flow
        val check = validateAmount(state.amountInput, balance.available, balance.overdraft)
        val amount = check.amount
        if (!check.canContinue || amount == null) return@flow
        emit(SendMoneyPartialState.ConfirmationReady(confirmationMapper.map(ConfirmationInput(draft(state, amount), account))))
    }

    private fun draft(state: SendMoneyUiState, amount: BigDecimal) = SubmitPaymentCommand(
        amount = amount,
        beneficiaryName = state.payeeName,
        sortCode = state.sortCode,
        accountNumber = state.accountNumber,
        reference = state.reference,
    )

    private fun back(): Flow<SendMoneyPartialState> = when (uiState.value.step) {
        SendMoneyStep.AMOUNT -> flowOfPartial(SendMoneyPartialState.StepChanged(SendMoneyStep.PAYEE))
        SendMoneyStep.CONFIRM -> flowOfPartial(SendMoneyPartialState.StepChanged(SendMoneyStep.AMOUNT))
        else -> emptyFlow()
    }

    // --- Step 3: approve -------------------------------------------------------

    private fun approve(): Flow<SendMoneyPartialState> = flow {
        val state = uiState.value
        if (state.isSubmitting || state.step != SendMoneyStep.CONFIRM) return@flow
        val balance = balanceForSubmit() ?: return@flow
        val check = validateAmount(state.amountInput, balance.available, balance.overdraft)
        val amount = check.amount
        if (!check.canContinue || amount == null) return@flow

        // New key for a new attempt; the SAME key when retrying after a network failure.
        val key = getIdempotencyKey(state.idempotencyKey)
        emit(SendMoneyPartialState.IdempotencyKeyAssigned(key))
        emit(SendMoneyPartialState.SubmittingChanged(true))
        paymentSimulator.simulate(state.selectedSimulation)

        submitPayment(draft(state, amount), key)
            .onSuccess { created ->
                if (state.saveAsPayee) {
                    savedPayeeRepository.savePayee(
                        Payee(name = state.payeeName, sortCode = state.sortCode, accountNumber = state.accountNumber),
                    )
                }
                emit(
                    SendMoneyPartialState.PaymentCreated(
                        paymentId = created.paymentId,
                        status = created.status.raw(),
                        progress = progressMapper.map(created.status),
                    ),
                )
                if (created.requiresExternalAuthorisation) {
                    _effect.send(SendMoneyEffect.LaunchAuthorisation(created.paymentId, created.resourceToken))
                }
                startPolling(created.paymentId)
            }
            .onError { error ->
                emit(SendMoneyPartialState.SubmittingChanged(false))
                when (error) {
                    DataError.NetworkError.UNAUTHORIZED -> _effect.send(SendMoneyEffect.NavigateToConnectBank)
                    // The wallet cannot cover it: nothing was created, and the balance on screen is out of date.
                    DataError.NetworkError.INSUFFICIENT_FUNDS -> {
                        emitFailure(PaymentFailureKind.INSUFFICIENT_FUNDS, STAGE_CREATING, REASON_INSUFFICIENT_FUNDS)
                        emitAll(load())
                    }
                    else -> _effect.send(SendMoneyEffect.ShowMessage(error.asUiText()))
                }
            }
    }

    /**
     * The selected account's balance. After process death the accounts reload can
     * have failed while the restored form is still on screen, so it is tried again
     * here, and the reason is shown if it still cannot be read.
     */
    private suspend fun FlowCollector<SendMoneyPartialState>.balanceForSubmit(): Balance? {
        selectedAccount()?.balance?.let { return it }
        when (val result = getPayableAccounts()) {
            is Result.Success -> {
                accounts = result.data
                selectedAccount()?.balance?.let { return it }
                _effect.send(SendMoneyEffect.ShowMessage(UiText.StringResource(R.string.send_account_unavailable)))
            }
            is Result.Error -> _effect.send(
                if (result.error == DataError.NetworkError.UNAUTHORIZED) {
                    SendMoneyEffect.NavigateToConnectBank
                } else {
                    SendMoneyEffect.ShowMessage(result.error.asUiText())
                },
            )
        }
        return null
    }

    // --- Step 4: authorising ---------------------------------------------------

    private fun startPolling(paymentId: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            observePaymentStatus(paymentId).collect { result -> onAction(SendMoneyAction.StatusReceived(result)) }
        }
    }

    private fun authorisationFinished(outcome: AuthorisationOutcome): Flow<SendMoneyPartialState> = flow {
        if (uiState.value.step != SendMoneyStep.AUTHORISING) return@flow
        when (outcome) {
            // Approved: the status keeps moving on its own and polling picks it up.
            AuthorisationOutcome.COMPLETED -> resumePolling()
            AuthorisationOutcome.CANCELLED -> {
                pollJob?.cancel()
                emitFailure(PaymentFailureKind.CANCELED, stage = STAGE_AUTHORIZING, reason = REASON_CANCELED)
            }
            AuthorisationOutcome.FAILED -> {
                _effect.send(SendMoneyEffect.ShowMessage(UiText.StringResource(R.string.send_authorisation_failed)))
                resumePolling()
            }
        }
    }

    /**
     * Starts a fresh poll. Needed when the SDK closes: while the app was behind the bank's page its
     * requests can fail, which ends the earlier poll before the payment reaches a final status.
     */
    private suspend fun FlowCollector<SendMoneyPartialState>.resumePolling() {
        val paymentId = uiState.value.paymentId ?: return
        emit(SendMoneyPartialState.PollingResumed)
        startPolling(paymentId)
    }

    private fun statusReceived(result: Result<PaymentStatusUpdate, DataError>): Flow<SendMoneyPartialState> = flow {
        when (result) {
            is Result.Error -> {
                if (uiState.value.step != SendMoneyStep.AUTHORISING) return@flow
                if (result.error == DataError.NetworkError.UNAUTHORIZED) {
                    _effect.send(SendMoneyEffect.NavigateToConnectBank)
                } else {
                    emit(SendMoneyPartialState.PollingStalled(result.error == DataError.NetworkError.REQUEST_TIMEOUT))
                }
            }
            is Result.Success -> {
                val update = result.data
                val state = uiState.value
                // Ignore a late poll for a payment that is no longer on screen (cancelled, abandoned).
                if (state.step != SendMoneyStep.AUTHORISING || state.paymentId != update.paymentId) return@flow
                when {
                    update.status == PaymentStatus.FAILED ->
                        emitFailure(mapFailureReason(update.failureReason), update.failureStage, update.failureReason)
                    update.status.isSuccess -> {
                        emit(SendMoneyPartialState.ProgressUpdated(update.status.raw(), progressMapper.map(update.status)))
                        emitSuccess(update)
                    }
                    else -> emit(SendMoneyPartialState.ProgressUpdated(update.status.raw(), progressMapper.map(update.status)))
                }
            }
        }
    }

    private suspend fun FlowCollector<SendMoneyPartialState>.emitFailure(
        kind: PaymentFailureKind,
        stage: String?,
        reason: String?,
    ) {
        emit(SendMoneyPartialState.PaymentFailed(failureMapper.map(FailureInput(kind, stage, reason))))
    }

    private suspend fun FlowCollector<SendMoneyPartialState>.emitSuccess(update: PaymentStatusUpdate) {
        val state = uiState.value
        // Read from the restored state, not the reloaded [accounts]: that reload can fail after
        // process death, and a payment that went through must still reach the success screen.
        val account = state.accounts.firstOrNull { it.accountId == state.selectedAccountId } ?: return
        val amount = BigDecimal(state.amountInput)
        // The balance has moved; re-fetch it for the "New balance" row.
        var newBalance: Balance? = null
        getPayableAccounts().onSuccess { reloaded ->
            newBalance = reloaded.firstOrNull { it.account.accountId == account.accountId }?.balance
        }
        emit(
            SendMoneyPartialState.PaymentSucceeded(
                status = update.status.raw(),
                success = successMapper.map(
                    SuccessInput(
                        amount = amount,
                        payeeName = state.payeeName,
                        fromAccountName = account.displayName,
                        status = update.status,
                        newBalance = newBalance,
                        paymentId = update.paymentId,
                    ),
                ),
            ),
        )
    }

    // --- Helpers -----------------------------------------------------------------

    private fun flowOfPartial(partial: SendMoneyPartialState): Flow<SendMoneyPartialState> = flow { emit(partial) }

    private fun sendEffect(effect: SendMoneyEffect): Flow<SendMoneyPartialState> = flow { _effect.send(effect) }

    private fun sendEffects(vararg effects: SendMoneyEffect): Flow<SendMoneyPartialState> = flow {
        effects.forEach { _effect.send(it) }
    }

    private fun PaymentStatus.raw(): String = name.lowercase()

    /** Keeps [this] key when the edited value did not actually change. */
    private fun String?.unlessChanged(before: String, after: String): String? = if (before == after) this else null

    private companion object {
        const val STAGE_AUTHORIZING = "authorizing"
        const val REASON_CANCELED = "canceled"
        const val STAGE_CREATING = "creating"
        const val REASON_INSUFFICIENT_FUNDS = "insufficient_funds"
    }
}
