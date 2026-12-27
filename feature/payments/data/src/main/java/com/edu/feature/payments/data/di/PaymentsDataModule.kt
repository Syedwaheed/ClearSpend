package com.edu.feature.payments.data.di

import com.edu.core.network.buildUnauthenticatedHttpClient
import com.edu.feature.payments.data.PaymentsConfig
import com.edu.feature.payments.data.fake.FakeConfirmationOfPayee
import com.edu.feature.payments.data.fake.FakePaymentsApi
import com.edu.feature.payments.data.fake.FakeWalletRepository
import com.edu.feature.payments.data.mapper.PaymentMapper
import com.edu.feature.payments.data.mapper.WalletMapper
import com.edu.feature.payments.data.remote.BackendPaymentsApi
import com.edu.feature.payments.data.remote.BackendPayoutsApi
import com.edu.feature.payments.data.remote.BackendWalletApi
import com.edu.feature.payments.data.repository.NoPaymentSimulator
import com.edu.feature.payments.data.repository.UnverifiedConfirmationOfPayee
import com.edu.feature.payments.data.repository.UuidIdempotencyKeyProvider
import com.edu.feature.payments.domain.repository.IdempotencyKeyProvider
import io.ktor.client.HttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

val PAYMENTS_HTTP_CLIENT = named("payments_http_client")

/** Backend can take ~50s to wake from its sleeping tier (android-integration.md), so reads get 60s. */
private const val BACKEND_REQUEST_TIMEOUT_MILLIS = 60_000L
private const val BACKEND_CONNECT_TIMEOUT_MILLIS = 15_000L

/**
 * Payments plumbing. Requires a [PaymentsConfig] in the graph. Both PaymentsApi
 * implementations are registered as concrete singletons; :app picks which one backs
 * `PaymentsApi` (and the simulator / Confirmation of Payee) so the choice lives in one
 * place. Repositories are bound in :app too. The client carries no logging plugin:
 * bodies hold bank details and the API key travels in a header.
 */
val paymentsDataModule = module {
    single<HttpClient>(PAYMENTS_HTTP_CLIENT) {
        buildUnauthenticatedHttpClient(
            baseUrl = get<PaymentsConfig>().baseUrl.trimEnd('/') + "/",
            requestTimeoutMillis = BACKEND_REQUEST_TIMEOUT_MILLIS,
            connectTimeoutMillis = BACKEND_CONNECT_TIMEOUT_MILLIS,
        )
    }
    single { BackendPaymentsApi(client = get(PAYMENTS_HTTP_CLIENT), config = get()) }
    single { BackendPayoutsApi(client = get(PAYMENTS_HTTP_CLIENT), config = get()) }
    single { BackendWalletApi(client = get(PAYMENTS_HTTP_CLIENT), config = get()) }
    single { WalletMapper() }
    single { FakePaymentsApi() }
    single { FakeWalletRepository() }
    single { FakeConfirmationOfPayee() }
    single { UnverifiedConfirmationOfPayee() }
    single { NoPaymentSimulator() }
    single { PaymentMapper() }
    single<IdempotencyKeyProvider> { UuidIdempotencyKeyProvider() }
}
