package com.edu.feature.wallet.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.backend.BackendConfig
import com.edu.core.network.backend.backendStatus
import com.edu.core.network.ktorclient.get
import com.edu.feature.wallet.data.remote.dto.WalletDto
import com.edu.feature.wallet.data.remote.dto.WalletTransactionsDto
import io.ktor.client.HttpClient

/** [WalletApi] for the ClearSpend backend: `GET /wallet` and `GET /wallet/transactions`, both with `X-API-Key`. */
class BackendWalletApi(
    private val client: HttpClient,
    private val config: BackendConfig,
) : WalletApi {

    override suspend fun getWallet(): Result<WalletDto, DataError.NetworkError> = client.get(
        route = WALLET_PATH,
        headers = authHeaders(),
        statusOverride = ::backendStatus,
    )

    override suspend fun getTransactions(
        from: String,
        to: String,
        cursor: String?,
    ): Result<WalletTransactionsDto, DataError.NetworkError> = client.get(
        route = "$WALLET_PATH/transactions",
        queryParameters = mapOf("from" to from, "to" to to, "cursor" to cursor),
        headers = authHeaders(),
        statusOverride = ::backendStatus,
    )

    private fun authHeaders(): Map<String, String> = mapOf("X-API-Key" to config.apiKey)

    private companion object {
        const val WALLET_PATH = "/wallet"
    }
}
