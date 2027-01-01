package com.edu.feature.payments.data.di

import com.edu.core.network.backend.BACKEND_HTTP_CLIENT
import com.edu.core.network.backend.BackendConfig
import com.edu.core.network.backend.backendNetworkModule
import com.edu.feature.payments.data.fake.FakeConfirmationOfPayee
import com.edu.feature.payments.data.fake.FakePaymentsApi
import com.edu.feature.payments.data.mapper.PaymentMapper
import com.edu.feature.payments.data.remote.BackendPaymentsApi
import com.edu.feature.payments.data.remote.BackendPayoutsApi
import com.edu.feature.payments.data.repository.NoPaymentSimulator
import com.edu.feature.payments.data.repository.UnverifiedConfirmationOfPayee
import com.edu.feature.payments.data.repository.UuidIdempotencyKeyProvider
import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider
import org.koin.dsl.module

/**
 * Payments plumbing. Requires a `BackendConfig` in the graph. Both PaymentsApi
 * implementations are registered as concrete singletons; :app picks which one backs
 * `PaymentsApi` (and the simulator / Confirmation of Payee) so the choice lives in one
 * place. Repositories are bound in :app too.
 */
val paymentsDataModule = module {
    includes(backendNetworkModule)

    single { BackendPaymentsApi(client = get(BACKEND_HTTP_CLIENT), config = get()) }
    single { BackendPayoutsApi(client = get(BACKEND_HTTP_CLIENT), config = get()) }
    single { FakePaymentsApi() }
    single { FakeConfirmationOfPayee() }
    single { UnverifiedConfirmationOfPayee() }
    single { NoPaymentSimulator() }
    single { PaymentMapper() }
    single<IdempotencyKeyProvider> { UuidIdempotencyKeyProvider() }
}
