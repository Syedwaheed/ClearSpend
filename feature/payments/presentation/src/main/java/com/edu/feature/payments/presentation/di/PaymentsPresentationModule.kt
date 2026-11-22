package com.edu.feature.payments.presentation.di

import com.edu.feature.payments.presentation.SendMoneyUiState
import com.edu.feature.payments.presentation.SendMoneyViewModel
import com.edu.feature.payments.presentation.mapper.AmountCheckUiMapper
import com.edu.feature.payments.presentation.mapper.AmountCheckUiMapperImpl
import com.edu.feature.payments.presentation.mapper.ConfirmationUiMapper
import com.edu.feature.payments.presentation.mapper.ConfirmationUiMapperImpl
import com.edu.feature.payments.presentation.mapper.FromAccountUiMapper
import com.edu.feature.payments.presentation.mapper.FromAccountUiMapperImpl
import com.edu.feature.payments.presentation.mapper.PayeeCheckUiMapper
import com.edu.feature.payments.presentation.mapper.PayeeCheckUiMapperImpl
import com.edu.feature.payments.presentation.mapper.PayeeUiMapper
import com.edu.feature.payments.presentation.mapper.PayeeUiMapperImpl
import com.edu.feature.payments.presentation.mapper.PaymentFailureUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentFailureUiMapperImpl
import com.edu.feature.payments.presentation.mapper.PaymentProgressUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentProgressUiMapperImpl
import com.edu.feature.payments.presentation.mapper.PaymentSuccessUiMapper
import com.edu.feature.payments.presentation.mapper.PaymentSuccessUiMapperImpl
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Send Money (24-38). Use cases and repositories come from :app. */
val paymentsPresentationModule = module {
    factory { SendMoneyUiState() }

    factory<FromAccountUiMapper> { FromAccountUiMapperImpl(amountFormatter = get(), ibanFormatter = get()) }
    factory<PayeeUiMapper> { PayeeUiMapperImpl(ibanFormatter = get()) }
    factory<PayeeCheckUiMapper> { PayeeCheckUiMapperImpl() }
    factory<AmountCheckUiMapper> { AmountCheckUiMapperImpl(amountFormatter = get()) }
    factory<ConfirmationUiMapper> { ConfirmationUiMapperImpl(amountFormatter = get(), ibanFormatter = get()) }
    factory<PaymentProgressUiMapper> { PaymentProgressUiMapperImpl() }
    factory<PaymentSuccessUiMapper> { PaymentSuccessUiMapperImpl(amountFormatter = get()) }
    factory<PaymentFailureUiMapper> { PaymentFailureUiMapperImpl() }

    viewModel {
        SendMoneyViewModel(
            savedStateHandle = get(),
            initialState = get(),
            getPayableAccounts = get(),
            getRecentPayees = get(),
            savedPayeeRepository = get(),
            balanceRepository = get(),
            sanitiseAmountInput = get(),
            validateAmount = get(),
            normaliseSortCode = get(),
            normaliseAccountNumber = get(),
            validatePayeeDetails = get(),
            getBankForSortCode = get(),
            checkPayee = get(),
            getIdempotencyKey = get(),
            submitPayment = get(),
            observePaymentStatus = get(),
            mapFailureReason = get(),
            paymentSimulator = get(),
            fromAccountMapper = get(),
            payeeMapper = get(),
            payeeCheckMapper = get(),
            amountCheckMapper = get(),
            confirmationMapper = get(),
            progressMapper = get(),
            successMapper = get(),
            failureMapper = get(),
        )
    }
}
