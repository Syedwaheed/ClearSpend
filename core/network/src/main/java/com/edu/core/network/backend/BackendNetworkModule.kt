package com.edu.core.network.backend

import com.edu.core.network.buildUnauthenticatedHttpClient
import io.ktor.client.HttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

val BACKEND_HTTP_CLIENT = named("backend_http_client")

/** Backend can take ~50s to wake from its sleeping tier (android-integration.md), so reads get 60s. */
private const val BACKEND_REQUEST_TIMEOUT_MILLIS = 60_000L
private const val BACKEND_CONNECT_TIMEOUT_MILLIS = 15_000L

/**
 * The one HTTP client for the ClearSpend backend, included by each feature that calls it.
 * Requires a [BackendConfig] in the graph. The client carries no logging plugin: bodies hold
 * bank details and the API key travels in a header.
 */
val backendNetworkModule = module {
    single<HttpClient>(BACKEND_HTTP_CLIENT) {
        buildUnauthenticatedHttpClient(
            baseUrl = get<BackendConfig>().baseUrl.trimEnd('/') + "/",
            requestTimeoutMillis = BACKEND_REQUEST_TIMEOUT_MILLIS,
            connectTimeoutMillis = BACKEND_CONNECT_TIMEOUT_MILLIS,
        )
    }
}
